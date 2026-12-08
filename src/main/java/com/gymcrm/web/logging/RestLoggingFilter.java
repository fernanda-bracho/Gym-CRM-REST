package com.gymcrm.web.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Component
public class RestLoggingFilter extends OncePerRequestFilter {

    public static final String TRANSACTION_ID_KEY = "transactionId";
    public static final String TRANSACTION_ID_HEADER = "X-Transaction-Id";

    private static final Logger log = LoggerFactory.getLogger(RestLoggingFilter.class);
    private static final int MAX_BODY_LENGTH = 2000;
    private static final int REQUEST_CACHE_LIMIT = 8192;
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String transactionId = UUID.randomUUID().toString();
        MDC.put(TRANSACTION_ID_KEY, transactionId);
        response.setHeader(TRANSACTION_ID_HEADER, transactionId);

        ContentCachingRequestWrapper wrappedRequest = new ContentCachingRequestWrapper(request, REQUEST_CACHE_LIMIT);        ContentCachingResponseWrapper wrappedResponse = new ContentCachingResponseWrapper(response);
        long start = System.nanoTime();
        try {
            chain.doFilter(wrappedRequest, wrappedResponse);
        } finally {
            long millis = (System.nanoTime() - start) / 1_000_000;
            logCall(wrappedRequest, wrappedResponse, millis);
            wrappedResponse.copyBodyToResponse();
            MDC.remove(TRANSACTION_ID_KEY);
        }
    }

    private void logCall(ContentCachingRequestWrapper request, ContentCachingResponseWrapper response,
                         long millis) {
        int status = response.getStatus();
        String endpoint = request.getMethod() + " " + request.getRequestURI() + queryOf(request);
        String requestBody = bodyOf(request.getContentAsByteArray());
        String responseBody = bodyOf(response.getContentAsByteArray());

        String format = "REST call {} -> status={} ({} ms) request=[{}] response=[{}]";
        if (status >= 500) {
            log.error(format, endpoint, status, millis, requestBody, responseBody);
        } else if (status >= 400) {
            log.warn(format, endpoint, status, millis, requestBody, responseBody);
        } else {
            log.info(format, endpoint, status, millis, requestBody, responseBody);
        }
    }

    private String queryOf(HttpServletRequest request) {
        String query = request.getQueryString();
        return query == null ? "" : "?" + SensitiveDataMasker.mask(query);
    }

    private String bodyOf(byte[] content) {
        if (content.length == 0) {
            return "";
        }
        String text = new String(content, StandardCharsets.UTF_8).replaceAll("\\s+", " ").trim();
        String masked = SensitiveDataMasker.mask(text);
        return masked.length() > MAX_BODY_LENGTH ? masked.substring(0, MAX_BODY_LENGTH) + "...(truncated)" : masked;
    }
}