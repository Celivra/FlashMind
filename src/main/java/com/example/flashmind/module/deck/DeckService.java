package com.example.flashmind.module.deck;

public interface DeckService {
    /** 在调用方事务内校验卡组归属，并保证归属在事务结束前不变。 */
    boolean ownsDeck(long userId, long deckId);
}
