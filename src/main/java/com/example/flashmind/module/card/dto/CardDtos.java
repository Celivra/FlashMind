package com.example.flashmind.module.card.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/** 定义手动制卡的请求校验和返回字段。批量创建时逐条校验问答内容。 */
public class CardDtos {
    public record CardCreateRequest(@NotBlank @Size(max = 5000) String question,
                                    @NotBlank @Size(max = 8000) String answer) {}

    public record CardUpdateRequest(@NotBlank @Size(max = 5000) String question,
                                    @NotBlank @Size(max = 8000) String answer) {}

    public record CardBatchCreateRequest(@NotEmpty @Valid List<CardCreateRequest> cards) {}

    public record CardVO(Long id, Long deckId, String question, String answer,
                         Integer sourceType, Long generationId,
                         java.time.LocalDateTime createdAt, java.time.LocalDateTime updatedAt) {}

    public record CardBatchItem(@NotBlank @Size(max = 5000) String question,
                                @NotBlank @Size(max = 8000) String answer) {}
}