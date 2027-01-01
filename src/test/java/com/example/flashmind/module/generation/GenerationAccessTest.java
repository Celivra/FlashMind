package com.example.flashmind.module.generation;

import com.example.flashmind.common.BizException;
import com.example.flashmind.module.deck.DeckService;
import com.example.flashmind.module.user.security.LoginUser;
import com.example.flashmind.module.user.security.LoginUserHolder;
import com.example.flashmind.module.user.service.UserServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 隔离数据库依赖，检查请求身份切换及写入生成记录前的卡组权限校验。 */
class GenerationAccessTest {
    @AfterEach
    void clearLogin() {
        LoginUserHolder.clear();
    }

    @Test
    void historyUsesCurrentLoginOnEveryRequest() {
        var store = mock(GenerationStore.class);
        var controller = new GenerationController(null, store, new UserServiceImpl(null, null));
        assertThrows(BizException.class, () -> controller.history(0, 20));
        verifyNoInteractions(store);

        for (long id : new long[]{7, 8}) {
            LoginUserHolder.set(new LoginUser(id, "user" + id));
            controller.history(0, 20);
            verify(store).history(id, 0, 20);
        }
    }

    @Test
    void rejectsForeignDeckBeforeWriting() {
        var decks = mock(DeckService.class);
        var records = mock(GenerationMapper.class);
        var store = new GenerationStore(records, null, decks);
        when(decks.ownsDeck(7, 10)).thenReturn(true);
        store.requireOwnedDeck(7, 10);
        var error = assertThrows(ResponseStatusException.class,
                () -> store.start(8, 10, "学习材料", 1, "test"));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(decks).ownsDeck(8, 10);
        verifyNoInteractions(records);
    }
}
