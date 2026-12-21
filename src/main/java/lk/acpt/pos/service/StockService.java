package lk.acpt.pos.service;

import lk.acpt.pos.entity.OrderItem;
import lk.acpt.pos.entity.User;

import java.util.List;

public interface StockService {

    void deductForOrder(String orderNo, List<OrderItem> items, User user);

    void restoreForOrder(String orderNo, List<OrderItem> items, String reason, User user);

    void adjustForOrderUpdate(String orderNo, List<OrderItem> oldItems, List<OrderItem> newItems, User user);
}
