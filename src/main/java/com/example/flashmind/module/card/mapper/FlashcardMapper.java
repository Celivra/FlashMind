package com.example.flashmind.module.card.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.flashmind.module.card.entity.Flashcard;

@Mapper
public interface FlashcardMapper extends BaseMapper<Flashcard> {
    @Delete("DELETE FROM review_record WHERE flashcard_id = #{cardId}")
    void deleteReviews(long cardId);

    @Delete("DELETE FROM learning_progress WHERE flashcard_id = #{cardId}")
    void deleteProgress(long cardId);

    @Delete("""
            DELETE r FROM review_record r JOIN flashcard c ON c.id = r.flashcard_id
            WHERE c.deck_id = #{deckId}
            """)
    void deleteDeckReviews(long deckId);

    @Delete("""
            DELETE p FROM learning_progress p JOIN flashcard c ON c.id = p.flashcard_id
            WHERE c.deck_id = #{deckId}
            """)
    void deleteDeckProgress(long deckId);
}
