package com.example.flashmind.module.deck.controller;

import com.example.flashmind.common.PageQuery;
import com.example.flashmind.common.PageResult;
import com.example.flashmind.common.Result;
import com.example.flashmind.module.deck.dto.DeckDtos.DeckCreateRequest;
import com.example.flashmind.module.deck.dto.DeckDtos.DeckUpdateRequest;
import com.example.flashmind.module.deck.dto.DeckDtos.DeckVO;
import com.example.flashmind.module.deck.DeckService;
import com.example.flashmind.module.user.security.LoginUserHolder;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/** 卡组管理入口。客户端提供目标卡组 ID，服务端从当前会话确定操作用户。 */
@RestController
@RequestMapping("/api/decks")
public class DeckController {
    private final DeckService deckService;

    public DeckController(DeckService deckService) { this.deckService = deckService; }

    @PostMapping
    public Result<DeckVO> create(@Valid @RequestBody DeckCreateRequest req) {
        return Result.ok(deckService.create(LoginUserHolder.get().id(), req));
    }

    @GetMapping
    public Result<PageResult<DeckVO>> page(@RequestParam(defaultValue = "1") long page,
                                           @RequestParam(defaultValue = "10") long size) {
        return Result.ok(deckService.page(LoginUserHolder.get().id(), new PageQuery(page, size)));
    }

    @GetMapping("/{id}")
    public Result<DeckVO> detail(@PathVariable Long id) {
        return Result.ok(deckService.detail(LoginUserHolder.get().id(), id));
    }

    @PutMapping("/{id}")
    public Result<DeckVO> update(@PathVariable Long id, @Valid @RequestBody DeckUpdateRequest req) {
        return Result.ok(deckService.update(LoginUserHolder.get().id(), id, req));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        deckService.delete(LoginUserHolder.get().id(), id);
        return Result.ok();
    }
}
