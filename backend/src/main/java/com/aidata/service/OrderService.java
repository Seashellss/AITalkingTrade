package com.aidata.service;

import com.aidata.dto.OrderCreateDTO;
import com.aidata.vo.OrderVO;

import java.util.List;

public interface OrderService {

    OrderVO createOrder(Long buyerUserId, OrderCreateDTO dto);

    OrderVO getOrderDetail(Long buyerUserId, Long orderId);

    List<OrderVO> listMyOrders(Long buyerUserId);

    void cancelOrder(Long buyerUserId, Long orderId);

    int expirePendingOrders();
}
