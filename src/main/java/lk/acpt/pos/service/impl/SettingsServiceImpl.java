package lk.acpt.pos.service.impl;

import lk.acpt.pos.dto.request.SettingsRequest;
import lk.acpt.pos.dto.response.SettingsResponse;
import lk.acpt.pos.entity.Settings;
import lk.acpt.pos.exception.ResourceNotFoundException;
import lk.acpt.pos.mapper.SettingsMapper;
import lk.acpt.pos.repository.SettingsRepository;
import lk.acpt.pos.service.SettingsService;
import lk.acpt.pos.util.MoneyUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class SettingsServiceImpl implements SettingsService {

    private final SettingsRepository settingsRepository;
    private final SettingsMapper settingsMapper;

    @Override
    @Transactional(readOnly = true)
    public SettingsResponse getSettings() {
        return settingsMapper.toResponse(getSettingsEntity());
    }

    @Override
    @Transactional
    public SettingsResponse updateSettings(SettingsRequest request) {
        Settings settings = getSettingsEntity();
        settingsMapper.updateEntity(request, settings);
        settings.setShopName(request.getShopName().trim());
        settings.setShopAddress(request.getShopAddress().trim());
        settings.setShopPhone(request.getShopPhone().trim());
        settings.setReceiptFooter(request.getReceiptFooter() != null ? request.getReceiptFooter().trim() : null);
        settings.setServiceChargePercent(MoneyUtil.scale(request.getServiceChargePercent()));
        settings.setMaxCashierDiscountPercent(MoneyUtil.scale(request.getMaxCashierDiscountPercent()));
        Settings saved = settingsRepository.save(settings);
        log.info("Updated shop settings");
        return settingsMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Settings getSettingsEntity() {
        return settingsRepository.findById(Settings.DEFAULT_ID)
                .orElseThrow(() -> new ResourceNotFoundException("Shop settings not initialized"));
    }
}
