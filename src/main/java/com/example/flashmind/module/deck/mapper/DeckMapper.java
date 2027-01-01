package com.example.flashmind.module.deck.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.flashmind.module.deck.entity.Deck;

@Mapper
public interface DeckMapper extends BaseMapper<Deck> {
    @Delete("DELETE FROM generation_record WHERE deck_id = #{deckId}")
    void deleteGenerations(long deckId);
}
