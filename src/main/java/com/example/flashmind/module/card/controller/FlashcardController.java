package com.example.flashmind.module.card.controller;

import com.example.flashmind.common.PageQuery;
import com.example.flashmind.common.PageResult;
import com.example.flashmind.common.Result;
import com.example.flashmind.module.card.dto.CardDtos.CardBatchCreateRequest;
import com.example.flashmind.module.card.dto.CardDtos.CardCreateRequest;
import com.example.flashmind.module.card.dto.CardDtos.CardUpdateRequest;
import com.example.flashmind.module.card.dto.CardDtos.CardVO;
import com.example.flashmind.module.card.service.FlashcardService;
import com.example.flashmind.module.user.security.LoginUserHolder;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 按卡组管理闪卡，也支持通过生成记录查询已保存的卡片。用户身份取自登录上下文。 */
@RestController
@RequestMapping("/api")
public class FlashcardController {
    private final FlashcardService cardService;

    public FlashcardController(FlashcardService cardService) { this.cardService = cardService; }

    @PostMapping("/decks/{deckId}/cards")
    public Result<CardVO> create(@PathVariable Long deckId, @Valid @RequestBody CardCreateRequest req) {
        return Result.ok(cardService.create(LoginUserHolder.get().id(), deckId, req));
    }

    @PostMapping("/decks/{deckId}/cards/batch")
    public Result<List<CardVO>> batchCreate(@PathVariable Long deckId,
                                            @Valid @RequestBody CardBatchCreateRequest req) {
        return Result.ok(cardService.batchCreate(LoginUserHolder.get().id(), deckId, req));
    }

    @GetMapping("/decks/{deckId}/cards")
    public Result<PageResult<CardVO>> page(@PathVariable Long deckId,
                                           @RequestParam(defaultValue = "1") long page,
                                           @RequestParam(defaultValue = "10") long size) {
        return Result.ok(cardService.page(LoginUserHolder.get().id(), deckId, new PageQuery(page, size)));
    }

    @GetMapping("/generations/{generationId}/cards")
    public Result<List<CardVO>> byGeneration(@PathVariable Long generationId) {
        return Result.ok(cardService.listByGeneration(LoginUserHolder.get().id(), generationId));
    }

    @GetMapping("/cards/{id}")
    public Result<CardVO> detail(@PathVariable Long id) {
        return Result.ok(cardService.detail(LoginUserHolder.get().id(), id));
    }

    @PutMapping("/cards/{id}")
    public Result<CardVO> update(@PathVariable Long id, @Valid @RequestBody CardUpdateRequest req) {
        return Result.ok(cardService.update(LoginUserHolder.get().id(), id, req));
    }

    @DeleteMapping("/cards/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        cardService.delete(LoginUserHolder.get().id(), id);
        return Result.ok();
    }
}