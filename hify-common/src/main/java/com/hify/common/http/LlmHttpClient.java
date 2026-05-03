package com.hify.common.http;

import lombok.extern.slf4j.Slf4j;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

@Slf4j
@Component
public class LlmHttpClient {

    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");

    private final okhttp3.OkHttpClient okHttpClient;

    public LlmHttpClient() {
        this.okHttpClient = new OkHttpClient.Builder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
    }

    public String post(String url, Map<String, String> headers, String body) {
        long start = System.currentTimeMillis();
        try {
            Request.Builder builder = new Request.Builder().url(url);
            if (headers != null) {
                headers.forEach(builder::addHeader);
            }
            builder.post(RequestBody.create(body, JSON));

            try (Response response = okHttpClient.newCall(builder.build()).execute()) {
                long elapsed = System.currentTimeMillis() - start;
                int code = response.code();
                String respBody = response.body() != null ? response.body().string() : "";

                log.info("[LlmHttp] POST {} → {} ({}ms)", url, code, elapsed);

                if (code == 200) {
                    return respBody;
                }
                throw mapError(code, url, respBody);
            }
        } catch (LlmApiException e) {
            throw e;
        } catch (SocketTimeoutException e) {
            long elapsed = System.currentTimeMillis() - start;
            log.warn("[LlmHttp] POST {} → TIMEOUT ({}ms)", url, elapsed);
            throw new LlmApiException(LlmApiException.ErrorType.TIMEOUT, "请求超时: " + url);
        } catch (IOException e) {
            long elapsed = System.currentTimeMillis() - start;
            log.error("[LlmHttp] POST {} → CONNECTION_ERROR ({}ms): {}", url, elapsed, e.getMessage());
            throw new LlmApiException(LlmApiException.ErrorType.CONNECTION_ERROR, "连接失败: " + e.getMessage());
        }
    }

    public void stream(String url, Map<String, String> headers, String body, Consumer<String> callback) {
        long start = System.currentTimeMillis();
        try {
            Request.Builder builder = new Request.Builder().url(url);
            if (headers != null) {
                headers.forEach(builder::addHeader);
            }
            builder.post(RequestBody.create(body, JSON));

            try (Response response = okHttpClient.newCall(builder.build()).execute()) {
                int code = response.code();
                if (code != 200) {
                    String respBody = response.body() != null ? response.body().string() : "";
                    long elapsed = System.currentTimeMillis() - start;
                    log.warn("[LlmStream] {} → {} ({}ms)", url, code, elapsed);
                    throw mapError(code, url, respBody);
                }

                if (response.body() == null) {
                    return;
                }

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(response.body().byteStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (!line.isEmpty()) {
                            callback.accept(line);
                        }
                    }
                }
                long elapsed = System.currentTimeMillis() - start;
                log.info("[LlmStream] {} → 200 COMPLETE ({}ms)", url, elapsed);
            }
        } catch (LlmApiException e) {
            throw e;
        } catch (SocketTimeoutException e) {
            long elapsed = System.currentTimeMillis() - start;
            log.warn("[LlmStream] {} → TIMEOUT ({}ms)", url, elapsed);
            throw new LlmApiException(LlmApiException.ErrorType.TIMEOUT, "流式请求超时: " + url);
        } catch (IOException e) {
            long elapsed = System.currentTimeMillis() - start;
            log.error("[LlmStream] {} → CONNECTION_ERROR ({}ms): {}", url, elapsed, e.getMessage());
            throw new LlmApiException(LlmApiException.ErrorType.CONNECTION_ERROR, "连接失败: " + e.getMessage());
        }
    }

    private LlmApiException mapError(int statusCode, String url, String body) {
        return switch (statusCode) {
            case 401, 403 -> new LlmApiException(LlmApiException.ErrorType.AUTH_FAILED, statusCode, url,
                    "认证失败 (" + statusCode + "): " + body);
            case 429 -> new LlmApiException(LlmApiException.ErrorType.RATE_LIMITED, statusCode, url,
                    "请求限流 (" + statusCode + "): " + body);
            default -> new LlmApiException(LlmApiException.ErrorType.SERVER_ERROR, statusCode, url,
                    "服务器错误 (" + statusCode + "): " + body);
        };
    }
}
