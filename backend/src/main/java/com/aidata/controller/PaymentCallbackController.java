package com.aidata.controller;

import com.aidata.payment.CallbackContext;
import com.aidata.service.PaymentService;
import com.aidata.vo.ResultVO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/payment/callback")
public class PaymentCallbackController {

    @Autowired
    private PaymentService paymentService;

    @PostMapping("/{provider}")
    public ResultVO<Void> handleCallback(HttpServletRequest request,
                                         @PathVariable("provider") String provider,
                                         @RequestBody(required = false) byte[] body) {
        CallbackContext context = new CallbackContext(
                collectHeaders(request),
                body == null ? new byte[0] : body,
                request.getContentType()
        );
        paymentService.handleCallback(provider, context);
        return ResultVO.success();
    }

    private Map<String, String> collectHeaders(HttpServletRequest request) {
        Map<String, String> headers = new LinkedHashMap<>();
        java.util.Enumeration<String> names = request.getHeaderNames();
        if (names == null) {
            return Collections.emptyMap();
        }
        while (names.hasMoreElements()) {
            String name = names.nextElement();
            headers.put(name, request.getHeader(name));
        }
        return headers;
    }
}
