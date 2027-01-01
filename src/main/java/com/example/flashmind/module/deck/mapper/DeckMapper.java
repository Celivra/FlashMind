package com.example.flashmind.module.deck.mapper;

import org.apache.ibatis.annotations.Mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.flashmind.module.deck.entity.Deck;

@Mapper
public interface DeckMapper extends BaseMapper<Deck> {
}
