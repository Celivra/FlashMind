package com.example.flashmind.module.generation;

import java.util.List;
import java.util.UUID;

public interface CardBatchWriter {
    // TODO 等待卡组模块组员提供 Spring Bean。校验用户对卡组的写权限，原子写入全部卡片。
    // 以 generationId 幂等，重复请求必须核对卡组和版本，避免写入成功后本地更新失败导致重复保存。
    void saveAll(String userId, String deckId, UUID generationId, int version, List<Generation.Card> cards);
}
