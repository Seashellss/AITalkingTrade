package com.aidata.config;

import com.aidata.exception.BusinessException;
import com.aidata.payment.PaymentSignatureException;
import com.aidata.vo.ResultVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResultVO<Void> handleBusinessException(BusinessException e) {
        log.warn("Business exception: {}", e.getMessage());
        return ResultVO.error(e.getMessage());
    }

    @ExceptionHandler(PaymentSignatureException.class)
    public ResponseEntity<ResultVO<Void>> handlePaymentSignatureException(PaymentSignatureException e) {
        log.warn("Payment callback signature verification failed: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ResultVO.error(401, "支付回调验签失败"));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResultVO<Void> handleNoResourceFoundException(NoResourceFoundException e) {
        log.warn("Resource not found: {}", e.getResourcePath());
        return ResultVO.error(404, "资源不存在");
    }

    @ExceptionHandler(Exception.class)
    public ResultVO<Void> handleException(Exception e) {
        log.error("System exception: {}", e.getMessage(), e);
        return ResultVO.error("系统繁忙，请稍后再试");
    }
}
