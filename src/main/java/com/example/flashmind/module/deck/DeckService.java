package com.example.flashmind.module.deck;

import com.example.flashmind.common.PageQuery;
import com.example.flashmind.common.PageResult;
import com.example.flashmind.module.deck.dto.DeckDtos.DeckCreateRequest;
import com.example.flashmind.module.deck.dto.DeckDtos.DeckUpdateRequest;
import com.example.flashmind.module.deck.dto.DeckDtos.DeckVO;

/** 提供卡组管理和跨模块的归属校验，供卡组接口与生成流程共同使用。 */
public interface DeckService {
    /** 在调用方事务内校验卡组归属，并保证归属在事务结束前不变。 */
    boolean ownsDeck(long userId, long deckId);

    DeckVO create(Long userId, DeckCreateRequest req);

    PageResult<DeckVO> page(Long userId, PageQuery query);

    DeckVO detail(Long userId, Long deckId);

    DeckVO update(Long userId, Long deckId, DeckUpdateRequest req);

    void delete(Long userId, Long deckId);
}
