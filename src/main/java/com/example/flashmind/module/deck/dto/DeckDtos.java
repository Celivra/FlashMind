package com.example.flashmind.module.deck.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 卡组创建和编辑请求只接收名称及简介，用户归属由服务端设置。 */
public class DeckDtos {
    public record DeckCreateRequest(@NotBlank @Size(max = 100) String name,
                                    @Size(max = 2000) String description) {}
    public record DeckUpdateRequest(@NotBlank @Size(max = 100) String name,
                                    @Size(max = 2000) String description) {}
    public record DeckVO(Long id, String name, String description,
                         java.time.LocalDateTime createdAt, java.time.LocalDateTime updatedAt) {}
}
