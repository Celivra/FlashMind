package com.example.flashmind;

import com.example.flashmind.module.generation.GeminiService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/** 调用真实 Gemini 服务的连通性测试，需要有效的模型配置和网络连接。 */
@SpringBootTest(classes = FlashMindApplication.class)
public class ApiTest {

    @Autowired
    GeminiService service;

    @Test
    public void apiTest() {
        String result = service.chat("你好，介绍一下你自己");
        System.out.println(result);
    }
}
