package com.example.flashmind.module.generation;

import com.example.flashmind.module.user.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 让请求经过真实安全过滤链，用模拟 Mapper 验证查询所用的用户 ID。 */
@SpringBootTest
class GenerationJwtTest {
    @Autowired WebApplicationContext context;
    @Autowired FilterChainProxy security;
    @Autowired JwtUtil jwt;
    @MockitoBean GenerationMapper records;

    @Test
    void historyUsesVerifiedTokenAndClearsIdentityBetweenRequests() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
        String path = "/api/generations";
        for (long id : new long[]{7, 8}) {
            String token = jwt.generate(id, "user" + id);
            mvc.perform(get(path).header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(content().json("{\"code\":200,\"message\":\"ok\",\"data\":[]}"));
            verify(records).history(id, 0, 20);
        }
        mvc.perform(get(path).param("page", "-1")
                        .header("Authorization", "Bearer " + jwt.generate(7L, "user7")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.data").hasJsonPath());
        mvc.perform(get(path)).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.data").hasJsonPath());
        mvc.perform(get(path).header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized());
        verifyNoMoreInteractions(records);
    }
}
