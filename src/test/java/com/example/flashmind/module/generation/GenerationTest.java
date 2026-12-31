package com.example.flashmind.module.generation;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GenerationTest {
    private static final String BASE = "/api/generations";
    private static final String CREATE = "{\"text\":\" 水的化学式是H2O。 \",\"count\":1}";
    private final JsonMapper mapper = JsonMapper.builder().build();
    private final DefaultListableBeanFactory beans = new DefaultListableBeanFactory();
    private String reply = "```json\n[{\"question\":\"水的化学式？\",\"answer\":\"H2O\"}]\n```";
    private MockMvc mvc;

    @BeforeEach
    void setup(@TempDir Path dir) {
        var gemini = new GeminiService("", "test", "http://localhost") {
            @Override public String chat(String input) {
                assertTrue(input.contains("水的化学式是H2O。"));
                return reply;
            }
        };
        var store = new GenerationStore(dir.toString(), mapper);
        var service = new GenerationService(gemini, store, mapper, beans.getBeanProvider(CardBatchWriter.class));
        mvc = MockMvcBuilders.standaloneSetup(new GenerationController(service, store)).build();
    }

    @Test
    void lifecycle() throws Exception {
        var result = mvc.perform(post(BASE).principal(() -> "u").contentType("application/json").content(CREATE))
                .andExpect(status().isCreated()).andReturn().getResponse();
        String path = BASE + "/" + mapper.readTree(result.getContentAsByteArray()).get("id").asString();
        mvc.perform(get(path).principal(() -> "v")).andExpect(status().isNotFound());
        mvc.perform(get(path).principal(() -> "u")).andExpect(status().isOk());
        String edit = """
                {"version":1,"cards":[{"question":"Q","answer":"A"},{"question":"Q2","answer":"A2"}]}
                """;
        mvc.perform(put(path + "/cards").principal(() -> "u").contentType("application/json").content(edit))
                .andExpect(status().isOk());
        mvc.perform(put(path + "/cards").principal(() -> "u").contentType("application/json").content(edit))
                .andExpect(status().isConflict());
        String save = "{\"version\":2,\"deckId\":\"d\"}";
        mvc.perform(post(path + "/save").principal(() -> "u").contentType("application/json").content(save))
                .andExpect(status().isServiceUnavailable());
        var calls = new AtomicInteger();
        beans.registerSingleton("writer", (CardBatchWriter) (user, deck, id, version, cards) -> {
            assertEquals("u", user);
            assertEquals(2, cards.size());
            assertEquals("A2", cards.get(1).answer());
            calls.incrementAndGet();
        });
        for (int i = 0; i < 2; i++)
            mvc.perform(post(path + "/save").principal(() -> "u").contentType("application/json").content(save))
                    .andExpect(status().isOk());
        assertEquals(1, calls.get());
    }

    @Test
    void failures() throws Exception {
        mvc.perform(post(BASE).contentType("application/json").content("{}")).andExpect(status().isBadRequest());
        for (String invalid : new String[]{"bad", "[]", "[{\"question\":1,\"answer\":\"A\"}]"}) {
            reply = invalid;
            mvc.perform(post(BASE).principal(() -> "u").contentType("application/json").content(CREATE))
                    .andExpect(status().isBadGateway());
        }
        var history = mvc.perform(get(BASE).principal(() -> "u")).andExpect(status().isOk()).andReturn().getResponse();
        var rows = mapper.readTree(history.getContentAsByteArray());
        assertEquals(3, rows.size());
        assertEquals("FAILED", rows.get(0).get("status").asString());
    }
}
