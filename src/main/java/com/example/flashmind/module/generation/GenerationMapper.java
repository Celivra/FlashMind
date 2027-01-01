package com.example.flashmind.module.generation;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import java.util.List;

@Mapper
public interface GenerationMapper extends BaseMapper<GenerationRecord> {
    /** 事务内锁住当前用户的记录，串行处理同一草稿的编辑和保存。 */
    @Select("SELECT * FROM generation_record WHERE user_id=#{userId} AND id=#{id} FOR UPDATE")
    GenerationRecord lock(long userId, long id);

    /** 只取摘要，避免把完整原文和卡片列表传到应用层。 */
    @Select("""
            SELECT id, created_at, LEFT(source_text,80) AS source_text,
                   COALESCE(JSON_LENGTH(result_data, '$.cards'),0) AS generated_count, status
            FROM generation_record WHERE user_id=#{userId}
            ORDER BY created_at DESC, id DESC LIMIT #{size} OFFSET #{offset}
            """)
    List<GenerationRecord> history(long userId, long offset, int size);
}
