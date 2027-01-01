package com.example.flashmind.module.generation;

import com.example.flashmind.common.GlobalExceptionHandler;
import com.example.flashmind.module.card.CardBatchWriter;
import com.example.flashmind.module.user.UserService;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.mockito.Mockito.mock;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import static org.mockito.Mockito.when;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.test.context.jdbc.Sql;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;


import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 使用独立测试库，预置用户 1、2 和属于用户 1 的卡组 10。每个测试结束回滚。 */
@SpringBootTest(properties = "spring.datasource.url=${GENERATION_TEST_URL}")
@EnabledIfEnvironmentVariable(named = "GENERATION_TEST_URL", matches = ".+")
@Transactional
@Sql(statements = {
        "INSERT INTO `user` (id, username, password) VALUES (1, 'gen_test_a', 'unused'), (2, 'gen_test_b', 'unused')",
        "INSERT INTO deck (id, user_id, name) VALUES (10, 1, '生成测试')"
})
class GenerationTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired GenerationStore store;
    private static final String BASE = "/api/generations";
    private static final String CREATE = "{\"text\":\" 水的化学式是H2O。 \",\"count\":1,\"deckId\":10}";
    private final JsonMapper mapper = JsonMapper.builder().build();
    private final DefaultListableBeanFactory beans = new DefaultListableBeanFactory();
    private String reply = "```json\n[{\"question\":\"水的化学式？\",\"answer\":\"H2O\"}]\n```";
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        var gemini = new GeminiService("", "test", "http://localhost") {
            @Override public String chat(String input) {
                assertTrue(input.contains("水的化学式是H2O。"));
                return reply;
            }
        };
        var service = new GenerationService(gemini, store, mapper, beans.getBeanProvider(CardBatchWriter.class));
        var users = mock(UserService.class);
        when(users.getUserId()).thenAnswer(invocation -> {
            var attrs = (ServletRequestAttributes) RequestContextHolder.currentRequestAttributes();
            var principal = attrs.getRequest().getUserPrincipal();
            return principal == null ? 0L : Long.parseLong(principal.getName());
        });
        mvc = MockMvcBuilders.standaloneSetup(new GenerationController(service, store, users))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void lifecycle() throws Exception {
        var result = mvc.perform(post(BASE).principal(() -> "1").contentType("application/json").content(CREATE))
                .andExpect(status().isCreated()).andReturn().getResponse();
        var created = mapper.readTree(result.getContentAsByteArray()).get("data");
        assertEquals("DRAFT", created.get("status").asString());
        assertEquals(" 水的化学式是H2O。 ", created.get("source").asString());
        assertEquals("test", created.get("modelName").asString());
        assertFalse(created.get("completedAt").isNull());
        String path = BASE + "/" + created.get("id").asString();
        mvc.perform(get(path).principal(() -> "2")).andExpect(status().isNotFound());
        mvc.perform(get(path).principal(() -> "1")).andExpect(status().isOk());
        String edit = """
                {"version":1,"cards":[{"question":"Q","answer":"A"},{"question":"Q2","answer":"A2"}]}
                """;
        mvc.perform(put(path + "/cards").principal(() -> "1").contentType("application/json").content(edit))
                .andExpect(status().isOk());
        mvc.perform(put(path + "/cards").principal(() -> "1").contentType("application/json").content(edit))
                .andExpect(status().isConflict());
        String save = "{\"version\":2,\"deckId\":10}";
        mvc.perform(post(path + "/save").principal(() -> "1").contentType("application/json").content(save))
                .andExpect(status().isServiceUnavailable());
        var calls = new AtomicInteger();
        beans.registerSingleton("writer", (CardBatchWriter) (user, deck, id, version, cards) -> {
            assertEquals(1L, user);
            assertEquals(2, cards.size());
            assertEquals("A2", cards.get(1).answer());
            calls.incrementAndGet();
        });
        for (int i = 0; i < 2; i++)
            mvc.perform(post(path + "/save").principal(() -> "1").contentType("application/json").content(save))
                    .andExpect(status().isOk());
        assertEquals(1, calls.get());
        var saved = store.get(1, Long.parseLong(created.get("id").asString()));
        assertEquals(Generation.Status.SAVED, saved.status());
        assertEquals(1, saved.generatedCount());
        assertEquals(2, saved.count());
        assertEquals(3, saved.version());
        assertEquals(2, store.history(1, 0, 1).get(0).count());
    }

    @Test
    void rejectsSaveAfterDeckTransfer() throws Exception {
        var response = mvc.perform(post(BASE).principal(() -> "1").contentType("application/json").content(CREATE))
                .andExpect(status().isCreated()).andReturn().getResponse();
        long id = mapper.readTree(response.getContentAsByteArray()).get("data").get("id").asLong();
        assertEquals(1, jdbc.update("UPDATE deck SET user_id = 2 WHERE id = 10"));
        mvc.perform(post(BASE + "/" + id + "/save").principal(() -> "1")
                        .contentType("application/json").content("{\"version\":1}"))
                .andExpect(status().isNotFound());
        assertEquals(Generation.Status.DRAFT, store.get(1, id).status());
    }

    @Test
    void failures() throws Exception {
        mvc.perform(post(BASE).contentType("application/json").principal(() -> "1").content("{}")).andExpect(status().isBadRequest());
        mvc.perform(post(BASE).contentType("application/json").content(CREATE)).andExpect(status().isUnauthorized());
        mvc.perform(post(BASE).principal(() -> "2").contentType("application/json").content(CREATE))
                .andExpect(status().isNotFound());
        for (String invalid : new String[]{"bad", "[]", "[{\"question\":1,\"answer\":\"A\"}]"}) {
            reply = invalid;
            mvc.perform(post(BASE).principal(() -> "1").contentType("application/json").content(CREATE))
                    .andExpect(status().isBadGateway());
        }
        var history = mvc.perform(get(BASE).principal(() -> "1")).andExpect(status().isOk()).andReturn().getResponse();
        var rows = mapper.readTree(history.getContentAsByteArray()).get("data");
        assertEquals(3, rows.size());
        assertEquals("FAILED", rows.get(0).get("status").asString());
    }
}
