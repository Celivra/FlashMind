package com.example.flashmind.module.card.mapper;

import org.apache.ibatis.annotations.Mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.flashmind.module.card.entity.Flashcard;

@Mapper
public interface FlashcardMapper extends BaseMapper<Flashcard> {
}
