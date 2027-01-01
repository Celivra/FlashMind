-- FlashMind 初始化脚本。请先选择目标数据库，已有同名表会跳过，不会更新其结构。
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `user` (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL COMMENT '密码哈希',
    nickname VARCHAR(50) NULL,
    email VARCHAR(100) NULL UNIQUE,
    avatar VARCHAR(255) NULL,
    status TINYINT NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户';

CREATE TABLE IF NOT EXISTS deck (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    description TEXT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_deck_user (user_id),
    CONSTRAINT fk_deck_user FOREIGN KEY (user_id) REFERENCES `user` (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='卡片集';

-- 闪卡通过 generation_id 引用生成记录，因此先创建生成记录表。
CREATE TABLE IF NOT EXISTS generation_record (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    deck_id BIGINT NOT NULL,
    source_text LONGTEXT NOT NULL COMMENT '用户提交的原始文本',
    model_name VARCHAR(100) NOT NULL,
    requested_count INT NULL COMMENT '未指定时为空',
    generated_count INT NOT NULL DEFAULT 0 COMMENT '模型实际生成数量，编辑后不变',
    result_data JSON NULL COMMENT '草稿版本 version 和问答列表 cards',
    status TINYINT NOT NULL DEFAULT 0 COMMENT '0待生成 1生成中 2待确认 3失败 4已保存',
    error_message TEXT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at DATETIME NULL COMMENT '模型生成成功或失败的时间',
    INDEX idx_generation_history (user_id, created_at, id),
    CONSTRAINT fk_generation_user FOREIGN KEY (user_id) REFERENCES `user` (id),
    CONSTRAINT fk_generation_deck FOREIGN KEY (deck_id) REFERENCES deck (id),
    CONSTRAINT chk_generation_status CHECK (status BETWEEN 0 AND 4)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI 生成记录';

CREATE TABLE IF NOT EXISTS flashcard (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    deck_id BIGINT NOT NULL,
    question TEXT NOT NULL,
    answer TEXT NOT NULL,
    source_type TINYINT NOT NULL COMMENT '0手动创建 1 AI生成',
    generation_id BIGINT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_flashcard_deck (deck_id),
    INDEX idx_flashcard_generation (generation_id),
    CONSTRAINT fk_flashcard_deck FOREIGN KEY (deck_id) REFERENCES deck (id),
    CONSTRAINT fk_flashcard_generation FOREIGN KEY (generation_id) REFERENCES generation_record (id),
    CONSTRAINT chk_flashcard_source CHECK (source_type IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='闪卡';

CREATE TABLE IF NOT EXISTS learning_progress (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    flashcard_id BIGINT NOT NULL,
    status TINYINT NOT NULL DEFAULT 0 COMMENT '0未学习 1学习中 2复习中',
    repetition_count INT NOT NULL DEFAULT 0 COMMENT '连续有效学习次数',
    review_count INT NOT NULL DEFAULT 0 COMMENT '累计学习复习次数',
    interval_days INT NOT NULL DEFAULT 0,
    last_review_at DATETIME NULL,
    next_review_date DATE NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_progress_user_card (user_id, flashcard_id),
    INDEX idx_progress_due (user_id, next_review_date),
    CONSTRAINT fk_progress_user FOREIGN KEY (user_id) REFERENCES `user` (id),
    CONSTRAINT fk_progress_card FOREIGN KEY (flashcard_id) REFERENCES flashcard (id),
    CONSTRAINT chk_progress_status CHECK (status BETWEEN 0 AND 2)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学习进度';

-- 提交评分时，应用应在同一事务中更新学习进度并插入复习记录。
CREATE TABLE IF NOT EXISTS review_record (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    flashcard_id BIGINT NOT NULL,
    progress_id BIGINT NOT NULL,
    review_type TINYINT NOT NULL COMMENT '0新卡学习 1复习',
    rating TINYINT NOT NULL COMMENT '0忘记 1困难 2记得 3简单',
    old_interval INT NOT NULL,
    new_interval INT NOT NULL,
    next_review_date DATE NOT NULL,
    duration_seconds INT NULL,
    reviewed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_review_history (user_id, reviewed_at),
    INDEX idx_review_card (flashcard_id),
    CONSTRAINT fk_review_user FOREIGN KEY (user_id) REFERENCES `user` (id),
    CONSTRAINT fk_review_card FOREIGN KEY (flashcard_id) REFERENCES flashcard (id),
    CONSTRAINT fk_review_progress FOREIGN KEY (progress_id) REFERENCES learning_progress (id),
    CONSTRAINT chk_review_type CHECK (review_type IN (0, 1)),
    CONSTRAINT chk_review_rating CHECK (rating BETWEEN 0 AND 3)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学习复习记录';
