package com.example.flashmind.module.generation;

import com.example.flashmind.module.user.UserService;
import com.example.flashmind.common.Result;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.springframework.http.HttpStatus.*;

/** 生成模块的 HTTP 入口。所有读写都使用服务端确定的记录归属。 */
@RestController
@CrossOrigin(origins = {"http://127.0.0.1:5500", "http://localhost:5500"}, allowCredentials = "true")
@RequestMapping("/api/generations")
public class GenerationController {
    public record Create(String text, Integer count, Long deckId) {}
    public record Edit(int version, List<Generation.Card> cards) {}
    public record Save(int version, Long deckId) {}

    private final GenerationService service;
    private final GenerationStore store;

    private final UserService userService;

    GenerationController(GenerationService service, GenerationStore store, UserService userService) {
        this.userService = userService;
        this.service = service;
        this.store = store;
    }

    /** 所有生成接口统一从用户模块获取身份。 */
    private long owner() {
        long id = userService.getUserId();
        if (id <= 0) throw new ResponseStatusException(UNAUTHORIZED, "请先登录");
        return id;
    }

    /** 根据学习文本创建草稿，未指定数量时默认生成 5 张。 */
    @PostMapping
    @ResponseStatus(CREATED)
    public Result<Generation> create(@RequestBody Create body) {
        return Result.ok(service.generate(owner(), body.deckId(), body.text(), body.count()));
    }

    /** 按创建时间倒序分页查询当前用户的生成历史，页码从 0 开始。 */
    @GetMapping
    public Result<List<Generation.Summary>> history(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        if (page < 0 || size < 1 || size > 100)
            throw new ResponseStatusException(BAD_REQUEST, "页码从 0 开始，每页 1–100 条");
        return Result.ok(store.history(owner(), page, size));
    }

    /** 查询单次生成详情，包括原文、卡片、版本和失败原因。 */
    @GetMapping("/{id}")
    public Result<Generation> preview(@PathVariable long id) {
        return Result.ok(store.get(owner(), id));
    }

    /** 用提交的完整卡片列表替换草稿，version 应取自最近一次查询或修改的结果。 */
    @PutMapping("/{id}/cards")
    public Result<Generation> edit(@PathVariable long id, @RequestBody Edit body) {
        return Result.ok(service.edit(owner(), id, body.version(), body.cards()));
    }

    /** 将指定版本的草稿批量保存到目标卡组。 */
    @PostMapping("/{id}/save")
    public Result<Generation> save(@PathVariable long id, @RequestBody Save body) {
        return Result.ok(service.save(
                owner(),
                id,
                body.version(),
                body.deckId()
        ));
    }
}
