package com.hify.common.log;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.UUID;

@Slf4j
public class RequestLogInterceptor implements HandlerInterceptor {

    private static final String TRACE_ID = "traceId";
    private static final long SLOW_THRESHOLD_MS = 1000;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String traceId = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        MDC.put(TRACE_ID, traceId);
        request.setAttribute("_startTime", System.currentTimeMillis());
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        try {
            long startTime = (long) request.getAttribute("_startTime");
            long elapsed = System.currentTimeMillis() - startTime;

            if (elapsed > SLOW_THRESHOLD_MS) {
                log.warn("{} {} → {} ({}ms) [SLOW]", request.getMethod(),
                        request.getRequestURI(), response.getStatus(), elapsed);
            } else {
                log.info("{} {} → {} ({}ms)", request.getMethod(),
                        request.getRequestURI(), response.getStatus(), elapsed);
            }
        } finally {
            MDC.remove(TRACE_ID);
        }
    }
}
