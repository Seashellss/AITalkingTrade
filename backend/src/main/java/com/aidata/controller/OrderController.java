package com.aidata.controller;

import com.aidata.dto.OrderCreateDTO;
import com.aidata.dto.OrderPayDTO;
import com.aidata.service.OrderService;
import com.aidata.service.PaymentService;
import com.aidata.vo.OrderVO;
import com.aidata.vo.PayResultVO;
import com.aidata.vo.ResultVO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/order")
public class OrderController {

    @Autowired
    private OrderService orderService;

    @Autowired
    private PaymentService paymentService;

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

    @PostMapping("/{id}/pay")
    public ResultVO<PayResultVO> pay(HttpServletRequest request,
                                     @PathVariable("id") Long id,
                                     @RequestBody(required = false) OrderPayDTO dto) {
        Long userId = (Long) request.getAttribute("userId");
        String provider = dto != null && StringUtils.hasText(dto.getProvider()) ? dto.getProvider() : null;
        String clientIp = dto != null && StringUtils.hasText(dto.getClientIp()) ? dto.getClientIp() : resolveClientIp(request);
        return ResultVO.success(paymentService.pay(userId, id, provider, clientIp));
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwarded)) {
            int comma = forwarded.indexOf(',');
            return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
        }
        String real = request.getHeader("X-Real-IP");
        if (StringUtils.hasText(real)) {
            return real.trim();
        }
        return request.getRemoteAddr();
    }
}
