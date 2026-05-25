package com.aidata.controller;

import com.aidata.dto.OrderCreateDTO;
import com.aidata.service.OrderService;
import com.aidata.vo.OrderVO;
import com.aidata.vo.ResultVO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/order")
public class OrderController {

    @Autowired
    private OrderService orderService;

    @PostMapping("/create")
    public ResultVO<OrderVO> create(HttpServletRequest request, @RequestBody OrderCreateDTO dto) {
        Long userId = (Long) request.getAttribute("userId");
        return ResultVO.success(orderService.createOrder(userId, dto));
    }

    @GetMapping("/list")
    public ResultVO<List<OrderVO>> list(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        return ResultVO.success(orderService.listMyOrders(userId));
    }

    @GetMapping("/{id}")
    public ResultVO<OrderVO> detail(HttpServletRequest request, @PathVariable("id") Long id) {
        Long userId = (Long) request.getAttribute("userId");
        return ResultVO.success(orderService.getOrderDetail(userId, id));
    }

    @PostMapping("/{id}/cancel")
    public ResultVO<Void> cancel(HttpServletRequest request, @PathVariable("id") Long id) {
        Long userId = (Long) request.getAttribute("userId");
        orderService.cancelOrder(userId, id);
        return ResultVO.success();
    }
}
