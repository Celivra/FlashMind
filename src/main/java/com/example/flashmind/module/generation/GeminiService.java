package com.example.flashmind.module.generation;

import java.time.Duration;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;

/** 封装 Gemini 请求与响应处理，具体的卡片格式由生成服务校验。 */
@Service
public class GeminiService {

    private final RestClient client;
    private final String model;
    private final String apiKey;

    public GeminiService(
            @Value("${gemini.api-key:${GEMINI_API_KEY:}}") String apiKey,
            @Value("${gemini.model:gemini-4-hydrogen}") String model,
            @Value("${gemini.url:https://generativelanguage.googleapis.com/v1beta/interactions}") String url) {
        this.apiKey = apiKey;
        this.model = model;

        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(90));
        this.client = RestClient.builder()
                .requestFactory(factory)
                .baseUrl(url)
                .build();
    }

    String modelName() { return model; }
    /** 发送一次独立请求，返回模型回答的正文。 */
    public String chat(String input) {
        if (input == null || input.isBlank()) {
            throw new IllegalArgumentException("输入内容不能为空");
        }
        // 只在调用时检查密钥，其他模块无需配置 Gemini 就能启动。
        if (apiKey.isBlank()) {
            throw new IllegalStateException("请在运行环境中设置 GEMINI_API_KEY");
        }

        JsonNode response;
        try {
            response = client.post()
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("x-goog-api-key", apiKey)
                    .body(Map.of("model", model, "input", input))
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientResponseException e) {
            throw new IllegalStateException("Gemini 请求失败，HTTP " + e.getStatusCode().value(), e);
        } catch (RestClientException e) {
            throw new IllegalStateException("Gemini 连接失败或响应格式异常", e);
        }

        return extractAnswer(response);
    }

    /** 仅接受已完成的响应，按返回顺序拼接模型输出中的文本片段。 */
    static String extractAnswer(JsonNode response) {
        if (response == null || !"completed".equals(response.path("status").asString(""))) {
            throw new IllegalStateException("Gemini 未完成本次请求");
        }

        // steps 中还可能有 thought 等步骤，不能用固定下标取回答。
        StringBuilder answer = new StringBuilder();
        for (JsonNode step : response.path("steps")) {
            if (!"model_output".equals(step.path("type").asString(""))) {
                continue;
            }
            for (JsonNode part : step.path("content")) {
                if ("text".equals(part.path("type").asString(""))) {
                    answer.append(part.path("text").asString(""));
                }
            }
        }
        if (answer.toString().isBlank()) {
            throw new IllegalStateException("Gemini 没有返回文本回答");
        }
        return answer.toString();
    }
}
