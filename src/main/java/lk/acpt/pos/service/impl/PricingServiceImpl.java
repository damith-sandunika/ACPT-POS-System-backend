package lk.acpt.pos.service.impl;

import lk.acpt.pos.dto.request.OrderCreateRequest;
import lk.acpt.pos.dto.request.OrderItemRequest;
import lk.acpt.pos.entity.MenuItem;
import lk.acpt.pos.entity.Settings;
import lk.acpt.pos.enums.DiscountType;
import lk.acpt.pos.enums.OrderType;
import lk.acpt.pos.enums.Role;
import lk.acpt.pos.exception.BusinessException;
import lk.acpt.pos.exception.DiscountLimitExceededException;
import lk.acpt.pos.exception.ResourceNotFoundException;
import lk.acpt.pos.service.PricingService;
import lk.acpt.pos.util.MoneyUtil;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class PricingServiceImpl implements PricingService {

    @Override
    public PricingResult calculate(
            OrderCreateRequest request,
            Map<Long, MenuItem> menuItemsById,
            Settings settings,
            Role userRole
    ) {
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new BusinessException("Order must contain at least one item");
        }

        List<LineDraft> drafts = new ArrayList<>(request.getItems().size());
        BigDecimal grossTotal = MoneyUtil.ZERO;
        BigDecimal itemDiscountTotal = MoneyUtil.ZERO;
        BigDecimal subTotal = MoneyUtil.ZERO;
        BigDecimal totalCost = MoneyUtil.ZERO;

        for (OrderItemRequest itemReq : request.getItems()) {
            MenuItem menuItem = menuItemsById.get(itemReq.getMenuItemId());
            if (menuItem == null) {
                throw new ResourceNotFoundException("Menu item not found with id: " + itemReq.getMenuItemId());
            }

            int qty = itemReq.getQuantity();
            BigDecimal unitPrice = MoneyUtil.scale(menuItem.getSellingPrice());
            BigDecimal unitCost = MoneyUtil.scale(menuItem.getCostPrice());
            BigDecimal lineSubtotal = MoneyUtil.scale(unitPrice.multiply(BigDecimal.valueOf(qty)));
            BigDecimal lineCost = MoneyUtil.scale(unitCost.multiply(BigDecimal.valueOf(qty)));

            BigDecimal discountAmount = calculateDiscount(
                    lineSubtotal, itemReq.getDiscountType(), itemReq.getDiscountValue(), "Item discount"
            );
            BigDecimal lineTotal = MoneyUtil.scale(lineSubtotal.subtract(discountAmount));

            drafts.add(new LineDraft(
                    menuItem,
                    menuItem.getName(),
                    unitPrice,
                    unitCost,
                    qty,
                    lineSubtotal,
                    itemReq.getDiscountValue() != null ? itemReq.getDiscountType() : null,
                    itemReq.getDiscountType() != null && itemReq.getDiscountValue() != null
                            ? MoneyUtil.scale(itemReq.getDiscountValue()) : null,
                    discountAmount,
                    lineTotal,
                    lineCost
            ));

            grossTotal = MoneyUtil.scale(grossTotal.add(lineSubtotal));
            itemDiscountTotal = MoneyUtil.scale(itemDiscountTotal.add(discountAmount));
            subTotal = MoneyUtil.scale(subTotal.add(lineTotal));
            totalCost = MoneyUtil.scale(totalCost.add(lineCost));
        }

        DiscountType billDiscountType = request.getBillDiscountValue() != null ? request.getBillDiscountType() : null;
        BigDecimal billDiscountValue = (billDiscountType != null && request.getBillDiscountValue() != null)
                ? MoneyUtil.scale(request.getBillDiscountValue()) : null;
        BigDecimal billDiscountAmount = calculateDiscount(
                subTotal, billDiscountType, billDiscountValue, "Bill discount"
        );

        // Cashier discount limit check: (itemDiscountTotal + billDiscountAmount) / grossTotal * 100 <= maxCashierDiscountPercent
        if (userRole == Role.CASHIER && grossTotal.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal totalDiscount = itemDiscountTotal.add(billDiscountAmount);
            BigDecimal maxPercent = settings.getMaxCashierDiscountPercent();
            if (totalDiscount.multiply(MoneyUtil.HUNDRED).compareTo(maxPercent.multiply(grossTotal)) > 0) {
                BigDecimal effectivePercent = MoneyUtil.safeDividePercent(totalDiscount, grossTotal);
                throw new DiscountLimitExceededException(
                        "Total discount (" + effectivePercent + "%) exceeds cashier limit of " + maxPercent + "%"
                );
            }
        }

        BigDecimal netAmount = MoneyUtil.scale(subTotal.subtract(billDiscountAmount));

        BigDecimal serviceChargePercent = MoneyUtil.ZERO;
        if (request.getOrderType() == OrderType.DINE_IN) {
            boolean applyServiceCharge = request.getApplyServiceCharge() == null || request.getApplyServiceCharge();
            if (!applyServiceCharge) {
                if (userRole != Role.ADMIN) {
                    throw new BusinessException("Only an admin can disable service charge");
                }
            } else {
                serviceChargePercent = MoneyUtil.scale(settings.getServiceChargePercent());
            }
        }

        BigDecimal serviceChargeAmount = MoneyUtil.percentage(netAmount, serviceChargePercent);
        BigDecimal grandTotal = MoneyUtil.scale(netAmount.add(serviceChargeAmount));

        // Allocate bill discount proportionally across lines, remainder on the last line
        List<PricedLine> pricedLines = allocateBillDiscount(drafts, subTotal, billDiscountAmount);

        return PricingResult.builder()
                .lines(pricedLines)
                .grossTotal(grossTotal)
                .itemDiscountTotal(itemDiscountTotal)
                .subTotal(subTotal)
                .billDiscountType(billDiscountType)
                .billDiscountValue(billDiscountValue)
                .billDiscountAmount(billDiscountAmount)
                .netAmount(netAmount)
                .serviceChargePercent(serviceChargePercent)
                .serviceChargeAmount(serviceChargeAmount)
                .grandTotal(grandTotal)
                .totalCost(totalCost)
                .build();
    }

    private BigDecimal calculateDiscount(
            BigDecimal baseAmount,
            DiscountType discountType,
            BigDecimal discountValue,
            String label
    ) {
        if (discountType == null || discountValue == null) {
            return MoneyUtil.ZERO;
        }
        if (discountValue.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(label + " cannot be negative");
        }
        if (discountType == DiscountType.PERCENTAGE) {
            if (discountValue.compareTo(MoneyUtil.HUNDRED) > 0) {
                throw new BusinessException(label + " percentage cannot exceed 100%");
            }
            return MoneyUtil.percentage(baseAmount, discountValue);
        }
        // FIXED: cap at baseAmount so line/bill never goes negative
        return MoneyUtil.scale(discountValue.min(baseAmount));
    }

    private List<PricedLine> allocateBillDiscount(
            List<LineDraft> drafts,
            BigDecimal subTotal,
            BigDecimal billDiscountAmount
    ) {
        List<PricedLine> result = new ArrayList<>(drafts.size());
        BigDecimal remaining = billDiscountAmount;
        boolean hasBillDiscount = billDiscountAmount.compareTo(BigDecimal.ZERO) > 0
                && subTotal.compareTo(BigDecimal.ZERO) > 0;

        for (int i = 0; i < drafts.size(); i++) {
            LineDraft d = drafts.get(i);
            BigDecimal allocated;
            if (!hasBillDiscount) {
                allocated = MoneyUtil.ZERO;
            } else if (i == drafts.size() - 1) {
                allocated = MoneyUtil.scale(remaining);
            } else {
                allocated = billDiscountAmount.multiply(d.lineTotal)
                        .divide(subTotal, MoneyUtil.MONEY_SCALE, RoundingMode.HALF_UP);
                remaining = remaining.subtract(allocated);
            }

            result.add(PricedLine.builder()
                    .menuItem(d.menuItem)
                    .itemName(d.itemName)
                    .unitPrice(d.unitPrice)
                    .unitCost(d.unitCost)
                    .quantity(d.quantity)
                    .lineSubtotal(d.lineSubtotal)
                    .discountType(d.discountType)
                    .discountValue(d.discountValue)
                    .discountAmount(d.discountAmount)
                    .lineTotal(d.lineTotal)
                    .allocatedBillDiscount(allocated)
                    .lineCost(d.lineCost)
                    .build());
        }
        return result;
    }

    private record LineDraft(
            MenuItem menuItem,
            String itemName,
            BigDecimal unitPrice,
            BigDecimal unitCost,
            int quantity,
            BigDecimal lineSubtotal,
            DiscountType discountType,
            BigDecimal discountValue,
            BigDecimal discountAmount,
            BigDecimal lineTotal,
            BigDecimal lineCost
    ) {
    }
}
