package com.example.flashmind.module.generation;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 模拟浏览器预检请求，检查生成接口允许的本地开发来源。 */
@org.springframework.boot.test.context.SpringBootTest
class GenerationCorsTest {
    @org.springframework.beans.factory.annotation.Autowired
    org.springframework.web.context.WebApplicationContext context;
    @Test
    void liveServerPreflight() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).build();
        for (String origin : new String[]{"http://127.0.0.1:5500", "http://localhost:5500"}) {
            mvc.perform(options("/api/generations")
                    .header("Origin", origin)
                    .header("Access-Control-Request-Method", "POST")
                    .header("Access-Control-Request-Headers", "content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", origin))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
        }
        mvc.perform(options("/api/generations").header("Origin", "https://example.org")
                .header("Access-Control-Request-Method", "POST"))
            .andExpect(status().isForbidden());
    }
}
