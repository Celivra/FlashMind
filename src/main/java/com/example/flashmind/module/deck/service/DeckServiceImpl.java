package com.example.flashmind.module.deck.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.example.flashmind.module.deck.DeckService;
import com.example.flashmind.common.BizException;
import com.example.flashmind.common.PageQuery;
import com.example.flashmind.common.PageResult;
import com.example.flashmind.module.card.entity.Flashcard;
import com.example.flashmind.module.card.mapper.FlashcardMapper;
import com.example.flashmind.module.deck.dto.DeckDtos.DeckCreateRequest;
import com.example.flashmind.module.deck.dto.DeckDtos.DeckUpdateRequest;
import com.example.flashmind.module.deck.dto.DeckDtos.DeckVO;
import com.example.flashmind.module.deck.entity.Deck;
import com.example.flashmind.module.deck.mapper.DeckMapper;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 按当前用户限定卡组查询范围，修改和删除前校验目标卡组的所有者。 */
@Service
public class DeckServiceImpl extends ServiceImpl<DeckMapper, Deck> implements DeckService {
    @Override
    public boolean ownsDeck(long userId, long deckId) {
        // 调用方的事务结束前锁定该卡组，防止检查通过后归属发生变化。
        return baseMapper.selectOne(new LambdaQueryWrapper<Deck>()
                .select(Deck::getId)
                .eq(Deck::getId, deckId)
                .eq(Deck::getUserId, userId)
                .last("FOR UPDATE")) != null;
    }

    private final FlashcardMapper cardMapper;

    public DeckServiceImpl(FlashcardMapper cardMapper) { this.cardMapper = cardMapper; }

    @Override
    public DeckVO create(Long userId, DeckCreateRequest req) {
        Deck deck = new Deck();
        deck.setUserId(userId);
        deck.setName(req.name().strip());
        deck.setDescription(req.description());
        save(deck);
        return toVO(deck);
    }

    @Override
    public PageResult<DeckVO> page(Long userId, PageQuery query) {
        Page<Deck> page = page(new Page<>(query.page(), query.size()),
                new LambdaQueryWrapper<Deck>().eq(Deck::getUserId, userId)
                        .orderByDesc(Deck::getUpdatedAt));
        return new PageResult<>(page.getTotal(), query.page(), query.size(),
                page.getRecords().stream().map(this::toVO).toList());
    }

    @Override
    public DeckVO detail(Long userId, Long deckId) {
        return toVO(mustOwn(userId, deckId));
    }

    @Override
    public DeckVO update(Long userId, Long deckId, DeckUpdateRequest req) {
        Deck deck = mustOwn(userId, deckId);
        deck.setName(req.name().strip());
        deck.setDescription(req.description());
        updateById(deck);
        return toVO(deck);
    }

    @Override
    @Transactional
    public void delete(Long userId, Long deckId) {
        Deck deck = baseMapper.selectOne(new LambdaQueryWrapper<Deck>()
                .eq(Deck::getId, deckId).last("FOR UPDATE"));
        checkOwner(userId, deck);
        // 复习记录同时引用进度和闪卡，闪卡又引用生成记录。
        cardMapper.deleteDeckReviews(deckId);
        cardMapper.deleteDeckProgress(deckId);
        cardMapper.delete(new LambdaQueryWrapper<Flashcard>().eq(Flashcard::getDeckId, deckId));
        // 若其他卡组仍引用这些生成记录，保留外键约束并回滚本次删除。
        try {
            baseMapper.deleteGenerations(deckId);
        } catch (DataIntegrityViolationException ex) {
            throw new BizException(409, "生成记录仍被其他数据引用，无法删除该卡组");
        }
        removeById(deckId);
    }

    private Deck mustOwn(Long userId, Long deckId) {
        return checkOwner(userId, getById(deckId));
    }

    private Deck checkOwner(Long userId, Deck deck) {
        if (deck == null) throw new BizException(404, "卡组不存在");
        if (!deck.getUserId().equals(userId)) throw new BizException(403, "无权访问该卡组");
        return deck;
    }

    private DeckVO toVO(Deck d) {
        return new DeckVO(d.getId(), d.getName(), d.getDescription(), d.getCreatedAt(), d.getUpdatedAt());
    }
}