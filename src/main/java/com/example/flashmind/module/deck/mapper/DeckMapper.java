package com.example.flashmind.module.deck.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.flashmind.module.deck.entity.Deck;

/** 卡组删除时使用的关联清理操作，由服务层负责权限检查及事务边界。 */
@Mapper
public interface DeckMapper extends BaseMapper<Deck> {
    @Delete("DELETE FROM generation_record WHERE deck_id = #{deckId}")
    void deleteGenerations(long deckId);
}
