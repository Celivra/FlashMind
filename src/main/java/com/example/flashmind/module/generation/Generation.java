package com.example.flashmind.module.generation;

import java.time.LocalDateTime;
import java.util.List;

/** 生成详情。count 是当前卡片数，generatedCount 保留模型最初的输出数量。 */
public record Generation(long id, LocalDateTime createdAt, String source, int count,
                         List<Card> cards, int version, Status status, long deckId, String error,
                         String modelName, Integer requestedCount, int generatedCount, LocalDateTime completedAt) {
    public record Card(String question, String answer) {}

    /** 保留接口的状态名称，数据库使用固定数字，避免枚举顺序变化影响历史数据。 */
    public enum Status {
        PENDING(0), GENERATING(1), DRAFT(2), FAILED(3), SAVED(4);

        @com.baomidou.mybatisplus.annotation.EnumValue
        final int code;

        Status(int code) {
            this.code = code;
        }
    }

    record Result(int version, List<Card> cards) {}
    public record Summary(long id, LocalDateTime createdAt, String excerpt, int count, Status status) {}
}
