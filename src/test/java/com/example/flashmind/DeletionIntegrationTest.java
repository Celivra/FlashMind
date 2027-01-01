package com.example.flashmind;

import com.example.flashmind.common.BizException;
import com.example.flashmind.module.card.service.FlashcardService;
import com.example.flashmind.module.deck.DeckService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "spring.datasource.url=${GENERATION_TEST_URL}")
@EnabledIfEnvironmentVariable(named = "GENERATION_TEST_URL", matches = ".+")
@Transactional
@Sql(statements = {
    "INSERT INTO `user` (id,username,password) VALUES (1,'delete_a','unused'),(2,'delete_b','unused')",
    "INSERT INTO deck (id,user_id,name) VALUES (10,1,'A'),(20,2,'B')",
    "INSERT INTO generation_record (id,user_id,deck_id,source_text,model_name,status) VALUES " +
        "(11,1,10,'saved','test',4),(12,1,10,'draft','test',2),(21,2,20,'other','test',4)",
    "INSERT INTO flashcard (id,deck_id,question,answer,source_type,generation_id) VALUES " +
        "(101,10,'Q','A',1,11),(102,10,'Q','A',0,NULL),(201,20,'Q','A',1,21)",
    "INSERT INTO learning_progress (id,user_id,flashcard_id) VALUES (101,1,101),(102,1,102),(201,2,201)",
    "INSERT INTO review_record (user_id,flashcard_id,progress_id,review_type,rating,old_interval,new_interval,next_review_date) " +
        "SELECT user_id,flashcard_id,id,0,2,0,1,CURRENT_DATE FROM learning_progress WHERE id IN (101,102,201)"
})
/** 在独立 MySQL 库验证删除顺序、权限与事务回滚。每个用例在测试事务内创建关联数据。 */
class DeletionIntegrationTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired FlashcardService cards;
    @Autowired DeckService decks;
    @Autowired TransactionTemplate transactions;

    private void assertCardTree(int id, int expected) {
        assertEquals(expected, jdbc.queryForObject("SELECT COUNT(*) FROM flashcard WHERE id=?", Integer.class, id));
        assertEquals(expected, jdbc.queryForObject("SELECT COUNT(*) FROM learning_progress WHERE flashcard_id=?", Integer.class, id));
        assertEquals(expected, jdbc.queryForObject("SELECT COUNT(*) FROM review_record WHERE flashcard_id=?", Integer.class, id));
    }

    private void assertDeck(int id, int expected, int generations) {
        assertEquals(expected, jdbc.queryForObject("SELECT COUNT(*) FROM deck WHERE id=?", Integer.class, id));
        assertEquals(generations, jdbc.queryForObject("SELECT COUNT(*) FROM generation_record WHERE deck_id=?", Integer.class, id));
    }

    @Test
    void singleCardPreservesHistoryAndOtherCards() {
        cards.delete(1L, 101L);
        assertCardTree(101, 0);
        assertCardTree(102, 1);
        assertDeck(10, 1, 2);
        assertCardTree(201, 1);
    }

    @Test
    void deckRemovesDraftsAndAllDependentRowsOnlyInThatDeck() {
        decks.delete(1L, 10L);
        assertDeck(10, 0, 0);
        assertCardTree(101, 0);
        assertCardTree(102, 0);
        assertDeck(20, 1, 1);
        assertCardTree(201, 1);
    }

    @Test
    void nonOwnerCannotDelete() {
        assertEquals(403, assertThrows(BizException.class, () -> cards.delete(2L, 101L)).getCode());
        assertEquals(403, assertThrows(BizException.class, () -> decks.delete(2L, 10L)).getCode());
        assertDeck(10, 1, 2);
        assertCardTree(101, 1);
        assertCardTree(102, 1);
    }

    @Test
    void unexpectedCrossDeckReferenceForcesRollback() {
        // 两个独立外键允许不一致的历史数据，不能为完成删除而清理其他卡组。
        jdbc.update("UPDATE flashcard SET generation_id=11 WHERE id=201");
        transactions.executeWithoutResult(status -> {
            assertEquals(409, assertThrows(BizException.class, () -> decks.delete(1L, 10L)).getCode());
            assertTrue(status.isRollbackOnly());
            assertCardTree(201, 1);
        });
    }
}
