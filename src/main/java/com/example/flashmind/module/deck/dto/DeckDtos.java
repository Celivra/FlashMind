package com.example.flashmind.module.deck.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class DeckDtos {
    public record DeckCreateRequest(@NotBlank @Size(max = 100) String name,
                                    @Size(max = 2000) String description) {}
    public record DeckUpdateRequest(@NotBlank @Size(max = 100) String name,
                                    @Size(max = 2000) String description) {}
    public record DeckVO(Long id, String name, String description,
                         java.time.LocalDateTime createdAt, java.time.LocalDateTime updatedAt) {}
}
