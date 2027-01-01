package com.example.flashmind.module.generation;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

/** 持久化对象。MyBatis-Plus 插入后将数据库生成的主键回填到 id。 */
@TableName("generation_record")
public class GenerationRecord {
    @TableId(type = IdType.AUTO)
    Long id;
    Long userId;
    Long deckId;
    String sourceText;
    String modelName;
    Integer requestedCount;
    Integer generatedCount;
    String resultData;
    Generation.Status status;
    String errorMessage;
    LocalDateTime createdAt;
    LocalDateTime completedAt;
}
