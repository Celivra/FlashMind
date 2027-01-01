package com.example.flashmind.module.card;

import com.example.flashmind.module.generation.Generation;

import java.util.List;

/** 生成模块与卡片模块之间的批量写入接口。只有全部卡片写入成功后，调用方才会标记为已保存。 */
public interface CardBatchWriter {
    // 校验用户对卡组的写权限，原子写入全部卡片。
    // 写入 flashcard 时使用 deck_id=deckId、source_type=1、generation_id=generationId，加入调用方事务。
    // 以 generationId 幂等，重复请求必须核对卡组和版本，避免写入成功后生成记录更新失败导致重复保存。
    void saveAll(long userId, long deckId, long generationId, int version, List<Generation.Card> cards);
}
