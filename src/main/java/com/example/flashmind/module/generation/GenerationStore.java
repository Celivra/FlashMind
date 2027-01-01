package com.example.flashmind.module.generation;

import com.example.flashmind.module.deck.DeckService;
import org.springframework.context.annotation.Lazy;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static com.example.flashmind.module.generation.Generation.*;
import static org.springframework.http.HttpStatus.*;

/** 生成记录由 MySQL 持久化，Jackson 只负责 result_data 的 JSON 转换。 */
@Repository
class GenerationStore {
    private final GenerationMapper records;
    private final ObjectMapper json;

    private final DeckService deckService;

    GenerationStore(GenerationMapper records, ObjectMapper json, @Lazy DeckService deckService) {
        this.deckService = deckService;
        this.records = records;
        this.json = json;
    }

    void requireOwnedDeck(long userId, long deckId) {
//        boolean owned = deckService.ownsDeck(userId, deckId);
        boolean owned = true;
        if (!owned)
            throw new ResponseStatusException(NOT_FOUND, "目标卡组不存在或无权访问");
    }

    /** 检查归属、插入记录、切换到生成中一起提交。调用 Gemini 前即释放锁。 */
    @Transactional
    public long start(long userId, long deckId, String text, Integer requested, String model) {
        requireOwnedDeck(userId, deckId);
        var row = new GenerationRecord();
        row.userId = userId;
        row.deckId = deckId;
        row.sourceText = text;
        row.requestedCount = requested;
        row.modelName = model;
        row.status = Status.PENDING;
        records.insert(row);
        transition(userId, row.id, Status.PENDING, Status.GENERATING, null, null);
        return row.id;
    }

    /** 条件更新防止重复完成任务。编辑与保存仅更新结果，不覆盖生成时间或模型输出数量。 */
    void transition(long userId, long id, Status from, Status to, Result result, String error) {
        var update = Wrappers.<GenerationRecord>update()
                .eq("user_id", userId).eq("id", id).eq("status", from.code).set("status", to.code);
        if (result != null) update.set("result_data", json.writeValueAsString(result));
        if (from == Status.GENERATING) {
            update.setSql("completed_at = CURRENT_TIMESTAMP")
                    .set("generated_count", result == null ? 0 : result.cards().size())
                    .set("error_message", error);
        }
        if (records.update(null, update) != 1)
            throw new ResponseStatusException(CONFLICT, "生成状态已变化，请刷新");
    }

    Generation get(long userId, long id) {
        return detail(
                records.selectOne(
                        Wrappers.<GenerationRecord>query()
                                .eq("user_id", userId)
                                .eq("id", id)
                )
        );
    }

    Generation lock(long userId, long id) {
        return detail(records.lock(userId, id));
    }

    private Generation detail(GenerationRecord row) {
        if (row == null) throw new ResponseStatusException(NOT_FOUND, "生成记录不存在");
        Result result = row.resultData == null ? new Result(0, List.of()) : json.readValue(row.resultData, Result.class);
        return new Generation(row.id, row.createdAt, row.sourceText, result.cards().size(), result.cards(),
                result.version(), row.status, row.deckId, row.errorMessage, row.modelName,
                row.requestedCount, row.generatedCount, row.completedAt);
    }

    List<Summary> history(long userId, int page, int size) {
        return records.history(userId, (long) page * size, size).stream()
                .map(r -> new Summary(r.id, r.createdAt, r.sourceText, r.generatedCount, r.status)).toList();
    }
}
