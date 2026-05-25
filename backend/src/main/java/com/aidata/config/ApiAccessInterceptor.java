package com.aidata.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.UUID;

@Slf4j
@Component
public class ApiAccessInterceptor implements HandlerInterceptor {

    private static final String ATTR_START_TIME = "apiAccessStartTime";
    private static final String ATTR_TRACE_ID = "apiAccessTraceId";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        request.setAttribute(ATTR_START_TIME, System.currentTimeMillis());
        request.setAttribute(ATTR_TRACE_ID, buildTraceId());
        return true;
    }

    @Override
    public void afterCompletion(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler,
            Exception ex
    ) {
        long startTime = resolveStartTime(request);
        long durationMs = Math.max(0L, System.currentTimeMillis() - startTime);
        String traceId = String.valueOf(request.getAttribute(ATTR_TRACE_ID));
        Object userId = request.getAttribute("userId");
        String method = request.getMethod();
        String path = normalizePath(request.getRequestURI());
        String queryString = request.getQueryString();
        String ip = resolveClientIp(request);
        int status = response.getStatus();
        String handlerName = resolveHandlerName(handler);

        if (queryString != null && !queryString.isBlank()) {
            path = path + "?" + queryString;
        }

        if (ex != null || status >= 500) {
            log.error(
                    "API request failed. traceId={}, method={}, path={}, status={}, userId={}, ip={}, handler={}, durationMs={}",
                    traceId,
                    method,
                    path,
                    status,
                    userId,
                    ip,
                    handlerName,
                    durationMs,
                    ex
            );
            return;
        }

        if (status >= 400) {
            log.warn(
                    "API request finished with warning. traceId={}, method={}, path={}, status={}, userId={}, ip={}, handler={}, durationMs={}",
                    traceId,
                    method,
                    path,
                    status,
                    userId,
                    ip,
                    handlerName,
                    durationMs
            );
            return;
        }

        log.info(
                "API request completed. traceId={}, method={}, path={}, status={}, userId={}, ip={}, handler={}, durationMs={}",
                traceId,
                method,
                path,
                status,
                userId,
                ip,
                handlerName,
                durationMs
        );
    }

    private long resolveStartTime(HttpServletRequest request) {
        Object value = request.getAttribute(ATTR_START_TIME);
        return value instanceof Long ? (Long) value : System.currentTimeMillis();
    }

    private String resolveHandlerName(Object handler) {
        if (handler instanceof HandlerMethod handlerMethod) {
            return handlerMethod.getBeanType().getSimpleName() + "#" + handlerMethod.getMethod().getName();
        }
        return handler == null ? "unknown" : handler.getClass().getSimpleName();
    }

    private String resolveClientIp(HttpServletRequest request) {
        String[] headers = {
                "X-Forwarded-For",
                "X-Real-IP",
                "Proxy-Client-IP",
                "WL-Proxy-Client-IP"
        };
        for (String header : headers) {
            String value = request.getHeader(header);
            if (value != null && !value.isBlank() && !"unknown".equalsIgnoreCase(value)) {
                int commaIndex = value.indexOf(',');
                return commaIndex > -1 ? value.substring(0, commaIndex).trim() : value.trim();
            }
        }
        return request.getRemoteAddr();
    }

    private String normalizePath(String path) {
        if (path == null || path.isBlank()) {
            return "/";
        }
        String normalized = path.trim();
        while (normalized.contains("//")) {
            normalized = normalized.replace("//", "/");
        }
        return normalized;
    }

    private String buildTraceId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }
}
