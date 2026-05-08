CREATE DATABASE IF NOT EXISTS aidatatrade DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE aidatatrade;

CREATE TABLE IF NOT EXISTS `user` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `openid` VARCHAR(64) NOT NULL COMMENT '微信OpenID',
    `unionid` VARCHAR(64) DEFAULT NULL COMMENT '微信UnionID',
    `nickname` VARCHAR(64) DEFAULT NULL COMMENT '昵称',
    `avatar_url` VARCHAR(255) DEFAULT NULL COMMENT '头像URL',
    `phone` VARCHAR(20) DEFAULT NULL COMMENT '手机号',
    `wallet_balance` DECIMAL(10,2) NOT NULL DEFAULT '0.00' COMMENT '钱包余额',
    `total_income` DECIMAL(10,2) NOT NULL DEFAULT '0.00' COMMENT '累计收入',
    `total_uploads` INT NOT NULL DEFAULT '0' COMMENT '累计上传数',
    `total_sales` INT NOT NULL DEFAULT '0' COMMENT '累计售出数',
    `status` TINYINT NOT NULL DEFAULT '1' COMMENT '状态：0-禁用 1-正常',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT NOT NULL DEFAULT '0' COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_openid` (`openid`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

CREATE TABLE IF NOT EXISTS `conversation` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `title` VARCHAR(128) DEFAULT NULL COMMENT '对话标题',
    `ai_platform` VARCHAR(32) DEFAULT NULL COMMENT 'AI平台',
    `upload_type` TINYINT NOT NULL DEFAULT '1' COMMENT '上传类型：1-文本粘贴 2-截图OCR 3-文件导入',
    `original_content` TEXT COMMENT '原始内容',
    `desensitized_content` TEXT COMMENT '脱敏后内容',
    `status` TINYINT NOT NULL DEFAULT '0' COMMENT '状态：0-待估值 1-已估值 2-已上架 3-已售出 4-已下架',
    `is_desensitized` TINYINT NOT NULL DEFAULT '0' COMMENT '是否已脱敏',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT NOT NULL DEFAULT '0' COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='对话记录表';

CREATE TABLE IF NOT EXISTS `conversation_round` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `conversation_id` BIGINT NOT NULL COMMENT '对话ID',
    `round_no` INT NOT NULL COMMENT '轮次序号',
    `role` VARCHAR(16) NOT NULL COMMENT '角色：user/assistant/system',
    `content` TEXT NOT NULL COMMENT '内容',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_conversation_id` (`conversation_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='对话轮次明细表';

CREATE TABLE IF NOT EXISTS `valuation_result` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `conversation_id` BIGINT NOT NULL COMMENT '对话ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `info_density_score` INT NOT NULL DEFAULT '0' COMMENT '信息密度得分(0-100)',
    `logic_score` INT NOT NULL DEFAULT '0' COMMENT '逻辑连贯性得分(0-100)',
    `professional_score` INT NOT NULL DEFAULT '0' COMMENT '领域专业度得分(0-100)',
    `innovation_score` INT NOT NULL DEFAULT '0' COMMENT '创新性得分(0-100)',
    `completeness_score` INT NOT NULL DEFAULT '0' COMMENT '完整性得分(0-100)',
    `total_score` INT NOT NULL DEFAULT '0' COMMENT '综合得分(0-100)',
    `estimated_price` DECIMAL(10,2) NOT NULL DEFAULT '0.00' COMMENT '预估价格(元)',
    `valuation_detail` TEXT COMMENT '估值详情JSON',
    `status` TINYINT NOT NULL DEFAULT '0' COMMENT '状态：0-待确认 1-用户接受 2-用户拒绝',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_conversation_id` (`conversation_id`),
    KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='AI估值结果表';