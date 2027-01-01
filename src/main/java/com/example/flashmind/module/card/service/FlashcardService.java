package com.example.flashmind.module.card.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.example.flashmind.common.BizException;
import com.example.flashmind.common.PageQuery;
import com.example.flashmind.common.PageResult;
import com.example.flashmind.module.card.dto.CardDtos.CardBatchCreateRequest;
import com.example.flashmind.module.card.dto.CardDtos.CardCreateRequest;
import com.example.flashmind.module.card.dto.CardDtos.CardUpdateRequest;
import com.example.flashmind.module.card.dto.CardDtos.CardVO;
import com.example.flashmind.module.card.entity.Flashcard;
import com.example.flashmind.module.card.mapper.FlashcardMapper;
import com.example.flashmind.module.deck.entity.Deck;
import com.example.flashmind.module.deck.mapper.DeckMapper;
import com.example.flashmind.module.card.CardBatchWriter;
import com.example.flashmind.module.generation.Generation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** 处理手动制卡及 AI 草稿入库。闪卡的访问权限由所属卡组决定。 */
@Service
public class FlashcardService extends ServiceImpl<FlashcardMapper, Flashcard> implements CardBatchWriter {
    private final DeckMapper deckMapper;

    public FlashcardService(DeckMapper deckMapper) { this.deckMapper = deckMapper; }

    public CardVO create(Long userId, Long deckId, CardCreateRequest req) {
        mustOwnDeck(userId, deckId);
        Flashcard card = new Flashcard();
        card.setDeckId(deckId);
        card.setQuestion(req.question().strip());
        card.setAnswer(req.answer().strip());
        card.setSourceType(0);
        save(card);
        return toVO(card);
    }

    @Transactional
    public List<CardVO> batchCreate(Long userId, Long deckId, CardBatchCreateRequest req) {
        mustOwnDeck(userId, deckId);
        List<Flashcard> entities = req.cards().stream().map(c -> {
            Flashcard f = new Flashcard();
            f.setDeckId(deckId);
            f.setQuestion(c.question().strip());
            f.setAnswer(c.answer().strip());
            f.setSourceType(0);
            return f;
        }).toList();
        saveBatch(entities);
        return entities.stream().map(this::toVO).toList();
    }

    public PageResult<CardVO> page(Long userId, Long deckId, PageQuery query) {
        mustOwnDeck(userId, deckId);
        Page<Flashcard> page = page(new Page<>(query.page(), query.size()),
                new LambdaQueryWrapper<Flashcard>().eq(Flashcard::getDeckId, deckId)
                        .orderByDesc(Flashcard::getUpdatedAt));
        return new PageResult<>(page.getTotal(), query.page(), query.size(),
                page.getRecords().stream().map(this::toVO).toList());
    }

    public List<CardVO> listByGeneration(Long userId, Long generationId) {
        // 先取当前用户自己的卡组，再按卡组过滤，避免把别人的卡查出来后被 403 挡住。
        List<Long> deckIds = deckMapper.selectList(new LambdaQueryWrapper<Deck>()
                        .select(Deck::getId)
                        .eq(Deck::getUserId, userId))
                .stream().map(Deck::getId).toList();
        if (deckIds.isEmpty()) return List.of();
        return list(new LambdaQueryWrapper<Flashcard>()
                .eq(Flashcard::getGenerationId, generationId)
                .in(Flashcard::getDeckId, deckIds))
                .stream().map(this::toVO).toList();
    }

    public CardVO detail(Long userId, Long cardId) {
        Flashcard card = mustOwnCard(userId, cardId);
        return toVO(card);
    }

    public CardVO update(Long userId, Long cardId, CardUpdateRequest req) {
        Flashcard card = mustOwnCard(userId, cardId);
        card.setQuestion(req.question().strip());
        card.setAnswer(req.answer().strip());
        updateById(card);
        return toVO(card);
    }

    @Transactional
    public void delete(Long userId, Long cardId) {
        Flashcard card = baseMapper.selectOne(new LambdaQueryWrapper<Flashcard>()
                .eq(Flashcard::getId, cardId).last("FOR UPDATE"));
        if (card == null) throw new BizException(404, "闪卡不存在");
        mustOwnDeck(userId, card.getDeckId());
        // 只清理这张卡的学习数据，保留可能被其他闪卡引用的生成记录。
        baseMapper.deleteReviews(cardId);
        baseMapper.deleteProgress(cardId);
        removeById(cardId);
    }

    /**
     * 生成模块保存草稿到卡组。以 generationId 幂等：重复调用不会重复写入。
     */
    @Override
    @Transactional
    public void saveAll(long userId, long deckId, long generationId, int version, List<Generation.Card> cards) {
        mustOwnDeck(userId, deckId);
        Long saved = baseMapper.selectCount(
                new LambdaQueryWrapper<Flashcard>().eq(Flashcard::getGenerationId, generationId));
        if (saved != null && saved > 0) return;
        List<Flashcard> entities = cards.stream().map(c -> {
            Flashcard f = new Flashcard();
            f.setDeckId(deckId);
            f.setQuestion(c.question().strip());
            f.setAnswer(c.answer().strip());
            f.setSourceType(1);
            f.setGenerationId(generationId);
            return f;
        }).toList();
        saveBatch(entities);
    }

    private Deck mustOwnDeck(Long userId, Long deckId) {
        Deck deck = deckMapper.selectById(deckId);
        if (deck == null) throw new BizException(404, "卡组不存在");
        if (!deck.getUserId().equals(userId)) throw new BizException(403, "无权访问该卡组");
        return deck;
    }

    /** 先根据闪卡找到真实卡组，再校验归属，避免依赖客户端传来的卡组 ID。 */
    private Flashcard mustOwnCard(Long userId, Long cardId) {
        Flashcard card = getById(cardId);
        if (card == null) throw new BizException(404, "闪卡不存在");
        mustOwnDeck(userId, card.getDeckId());
        return card;
    }

    private CardVO toVO(Flashcard c) {
        return new CardVO(c.getId(), c.getDeckId(), c.getQuestion(), c.getAnswer(),
                c.getSourceType(), c.getGenerationId(), c.getCreatedAt(), c.getUpdatedAt());
    }
}