package com.example.flashmind.module.generation;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record Generation(UUID id, Instant createdAt, String source, int count,
                         List<Card> cards, int version, Status status, String deckId, String error) {
    public record Card(String question, String answer) {}
    public enum Status { DRAFT, SAVED, FAILED }

    public record Summary(UUID id, Instant createdAt, String excerpt, int count, Status status) {}

    Summary summary() {
        return new Summary(id, createdAt, source.substring(0,
                source.offsetByCodePoints(0, Math.min(80, source.codePointCount(0, source.length())))), count, status);
    }
}
