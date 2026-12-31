package com.example.flashmind.module.generation;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/generations")
public class GenerationController {
    public record Create(String text, Integer count) {}
    public record Edit(int version, List<Generation.Card> cards) {}
    public record Save(int version, String deckId) {}

    private final GenerationService service;
    private final GenerationStore store;

    GenerationController(GenerationService service, GenerationStore store) {
        this.service = service;
        this.store = store;
    }

    private String owner(HttpServletRequest request) {
        // TODO 等待用户模块组员将稳定的用户 ID 接入 Principal。匿名预览仅在当前会话可用。
        var principal = request.getUserPrincipal();
        if (principal != null) return "user:" + principal.getName();
        var session = request.getSession();
        synchronized (session) {
            String key = "generation.owner";
            if (session.getAttribute(key) == null) session.setAttribute(key, UUID.randomUUID());
            return "session:" + session.getAttribute(key);
        }
    }

    @PostMapping
    @ResponseStatus(CREATED)
    public Generation create(HttpServletRequest request, @RequestBody Create body) throws IOException {
        return service.generate(owner(request), body.text(), body.count() == null ? 5 : body.count());
    }

    @GetMapping
    public List<Generation.Summary> history(HttpServletRequest request,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) throws IOException {
        if (page < 0 || size < 1 || size > 100)
            throw new ResponseStatusException(BAD_REQUEST, "页码从 0 开始，每页 1–100 条");
        return store.history(owner(request), page, size);
    }

    @GetMapping("/{id}")
    public Generation preview(HttpServletRequest request, @PathVariable UUID id) {
        return store.get(owner(request), id);
    }

    @PutMapping("/{id}/cards")
    public Generation edit(HttpServletRequest request, @PathVariable UUID id, @RequestBody Edit body) throws IOException {
        return service.edit(owner(request), id, body.version(), body.cards());
    }

    @PostMapping("/{id}/save")
    public Generation save(HttpServletRequest request, @PathVariable UUID id, @RequestBody Save body) throws IOException {
        return service.save(owner(request), id, body.version(), body.deckId());
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String, String>> error(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode()).body(Map.of("message",
                ex.getReason() == null ? "请求失败" : ex.getReason()));
    }
}
