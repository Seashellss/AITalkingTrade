SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS aidatatrade DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE aidatatrade;

CREATE TABLE IF NOT EXISTS `t_user` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    `openid` VARCHAR(64) NOT NULL COMMENT 'WeChat openid',
    `unionid` VARCHAR(64) DEFAULT NULL COMMENT 'WeChat unionid',
    `account` VARCHAR(64) DEFAULT NULL COMMENT 'Web account',
    `password_hash` VARCHAR(255) DEFAULT NULL COMMENT 'Password hash',
    `nickname` VARCHAR(64) DEFAULT NULL COMMENT 'Display name',
    `avatar_url` VARCHAR(255) DEFAULT NULL COMMENT 'Avatar url',
    `phone` VARCHAR(20) DEFAULT NULL COMMENT 'Phone',
    `wallet_balance` DECIMAL(10,2) NOT NULL DEFAULT '0.00' COMMENT 'Wallet balance',
    `total_income` DECIMAL(10,2) NOT NULL DEFAULT '0.00' COMMENT 'Total income',
    `total_uploads` INT NOT NULL DEFAULT '0' COMMENT 'Upload count',
    `total_sales` INT NOT NULL DEFAULT '0' COMMENT 'Sale count',
    `status` TINYINT NOT NULL DEFAULT '1' COMMENT '0-disabled 1-active',
    `last_login_at` DATETIME DEFAULT NULL COMMENT 'Last login time',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    `deleted` TINYINT NOT NULL DEFAULT '0' COMMENT 'Logical delete',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_openid` (`openid`),
    UNIQUE KEY `uk_account` (`account`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='User';

CREATE TABLE IF NOT EXISTS `t_conversation` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    `user_id` BIGINT NOT NULL COMMENT 'User id',
    `title` VARCHAR(128) DEFAULT NULL COMMENT 'Conversation title',
    `ai_platform` VARCHAR(32) DEFAULT NULL COMMENT 'AI platform',
    `upload_type` TINYINT NOT NULL DEFAULT '1' COMMENT '1-text 2-ocr 3-file',
    `original_content` TEXT COMMENT 'Original content',
    `desensitized_content` TEXT COMMENT 'Desensitized content',
    `status` TINYINT NOT NULL DEFAULT '0' COMMENT '0-pending 1-valuated 2-on-sale 3-sold 4-off-sale',
    `is_desensitized` TINYINT NOT NULL DEFAULT '0' COMMENT 'Whether seller accepted desensitized result',
    `authorized_for_sale` TINYINT NOT NULL DEFAULT '0' COMMENT 'Whether authorized for sale',
    `authorized_at` DATETIME DEFAULT NULL COMMENT 'Authorization time',
    `last_exported_at` DATETIME DEFAULT NULL COMMENT 'Last export time',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    `deleted` TINYINT NOT NULL DEFAULT '0' COMMENT 'Logical delete',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Conversation asset';

CREATE TABLE IF NOT EXISTS `t_conversation_round` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    `conversation_id` BIGINT NOT NULL COMMENT 'Conversation id',
    `round_no` INT NOT NULL COMMENT 'Round number',
    `role` VARCHAR(16) NOT NULL COMMENT 'user assistant system',
    `content` TEXT NOT NULL COMMENT 'Round content',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    PRIMARY KEY (`id`),
    KEY `idx_conversation_id` (`conversation_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Conversation rounds';

CREATE TABLE IF NOT EXISTS `t_valuation_result` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    `conversation_id` BIGINT NOT NULL COMMENT 'Conversation id',
    `user_id` BIGINT NOT NULL COMMENT 'User id',
    `info_density_score` INT NOT NULL DEFAULT '0' COMMENT 'Information density score',
    `logic_score` INT NOT NULL DEFAULT '0' COMMENT 'Logic score',
    `professional_score` INT NOT NULL DEFAULT '0' COMMENT 'Professional score',
    `innovation_score` INT NOT NULL DEFAULT '0' COMMENT 'Innovation score',
    `completeness_score` INT NOT NULL DEFAULT '0' COMMENT 'Completeness score',
    `total_score` INT NOT NULL DEFAULT '0' COMMENT 'Total score',
    `estimated_price` DECIMAL(10,2) NOT NULL DEFAULT '0.00' COMMENT 'Estimated price',
    `valuation_detail` TEXT COMMENT 'Valuation detail JSON',
    `status` TINYINT NOT NULL DEFAULT '0' COMMENT '0-pending 1-accepted 2-rejected',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_conversation_id` (`conversation_id`),
    KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Valuation result';

CREATE TABLE IF NOT EXISTS `t_listing` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    `conversation_id` BIGINT NOT NULL COMMENT 'Source conversation id',
    `seller_user_id` BIGINT NOT NULL COMMENT 'Seller user id',
    `title` VARCHAR(160) DEFAULT NULL COMMENT 'Listing title',
    `summary` TEXT COMMENT 'Listing summary',
    `category` VARCHAR(64) DEFAULT NULL COMMENT 'Category',
    `tags` VARCHAR(255) DEFAULT NULL COMMENT 'Comma separated tags',
    `use_case` VARCHAR(255) DEFAULT NULL COMMENT 'Suggested use case',
    `delivery_format` VARCHAR(32) NOT NULL DEFAULT 'JSONL' COMMENT 'Delivery format',
    `ask_price` DECIMAL(10,2) NOT NULL DEFAULT '0.00' COMMENT 'Ask price',
    `quality_score` DECIMAL(5,2) DEFAULT NULL COMMENT 'Quality score',
    `round_count` INT NOT NULL DEFAULT '0' COMMENT 'Round count',
    `intent_count` INT NOT NULL DEFAULT '0' COMMENT 'Purchase intent count',
    `status` TINYINT NOT NULL DEFAULT '1' COMMENT '0-draft 1-published 2-sold 3-off-sale',
    `published_at` DATETIME DEFAULT NULL COMMENT 'Published time',
    `last_inquired_at` DATETIME DEFAULT NULL COMMENT 'Last inquiry time',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    `deleted` TINYINT NOT NULL DEFAULT '0' COMMENT 'Logical delete',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_conversation_id` (`conversation_id`),
    KEY `idx_seller_user_id` (`seller_user_id`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Marketplace listing';

CREATE TABLE IF NOT EXISTS `t_purchase_intent` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    `listing_id` BIGINT NOT NULL COMMENT 'Listing id',
    `conversation_id` BIGINT NOT NULL COMMENT 'Conversation id',
    `seller_user_id` BIGINT NOT NULL COMMENT 'Seller user id',
    `buyer_name` VARCHAR(80) NOT NULL COMMENT 'Buyer name',
    `buyer_email` VARCHAR(160) NOT NULL COMMENT 'Buyer email',
    `buyer_org` VARCHAR(160) DEFAULT NULL COMMENT 'Buyer organization',
    `use_case` VARCHAR(255) DEFAULT NULL COMMENT 'Use case',
    `message` TEXT COMMENT 'Buyer message',
    `status` TINYINT NOT NULL DEFAULT '0' COMMENT '0-pending 1-contacted 2-closed 3-won',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    `deleted` TINYINT NOT NULL DEFAULT '0' COMMENT 'Logical delete',
    PRIMARY KEY (`id`),
    KEY `idx_listing_id` (`listing_id`),
    KEY `idx_seller_user_id` (`seller_user_id`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Buyer purchase intent';

CREATE TABLE IF NOT EXISTS `t_order` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    `buyer_user_id` BIGINT NOT NULL COMMENT 'Buyer user id',
    `status` TINYINT NOT NULL DEFAULT '0' COMMENT '0-pending_payment 1-paid 2-cancelled 3-refunded 4-payment_failed',
    `total_amount` DECIMAL(10,2) NOT NULL DEFAULT '0.00' COMMENT 'Total amount in currency',
    `currency` VARCHAR(8) NOT NULL DEFAULT 'CNY' COMMENT 'ISO 4217 currency code',
    `payment_provider` VARCHAR(32) DEFAULT NULL COMMENT 'mock/wechat/stripe',
    `payment_no` VARCHAR(96) DEFAULT NULL COMMENT 'Provider order number, idempotency key',
    `paid_at` DATETIME DEFAULT NULL COMMENT 'Time when payment confirmed',
    `expires_at` DATETIME DEFAULT NULL COMMENT 'Time after which an unpaid order is auto-cancelled',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    `deleted` TINYINT NOT NULL DEFAULT '0' COMMENT 'Logical delete',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_payment_no` (`payment_no`),
    KEY `idx_buyer_user_id` (`buyer_user_id`),
    KEY `idx_status` (`status`),
    KEY `idx_expires_at` (`expires_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Marketplace order';

CREATE TABLE IF NOT EXISTS `t_order_item` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    `order_id` BIGINT NOT NULL COMMENT 'Order id',
    `listing_id` BIGINT NOT NULL COMMENT 'Listing id at purchase time',
    `conversation_id` BIGINT NOT NULL COMMENT 'Underlying conversation id',
    `seller_user_id` BIGINT NOT NULL COMMENT 'Seller user id',
    `title_snapshot` VARCHAR(160) DEFAULT NULL COMMENT 'Listing title at purchase time',
    `unit_price` DECIMAL(10,2) NOT NULL DEFAULT '0.00' COMMENT 'Listing ask_price at purchase time',
    `platform_fee` DECIMAL(10,2) NOT NULL DEFAULT '0.00' COMMENT 'Platform commission',
    `seller_amount` DECIMAL(10,2) NOT NULL DEFAULT '0.00' COMMENT 'Amount credited to seller',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    PRIMARY KEY (`id`),
    KEY `idx_order_id` (`order_id`),
    KEY `idx_seller_user_id` (`seller_user_id`),
    KEY `idx_listing_id` (`listing_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Line item snapshot for an order';

CREATE TABLE IF NOT EXISTS `t_wallet_transaction` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    `user_id` BIGINT NOT NULL COMMENT 'Owner user id (0 reserved for platform account)',
    `type` TINYINT NOT NULL COMMENT '1-sale_income 2-platform_fee 3-withdrawal 4-refund 5-manual_adjust',
    `amount` DECIMAL(10,2) NOT NULL COMMENT 'Signed amount, positive=credit, negative=debit',
    `balance_after` DECIMAL(10,2) NOT NULL DEFAULT '0.00' COMMENT 'User wallet balance after this transaction',
    `related_order_id` BIGINT DEFAULT NULL COMMENT 'Related order id',
    `related_listing_id` BIGINT DEFAULT NULL COMMENT 'Related listing id',
    `memo` VARCHAR(255) DEFAULT NULL COMMENT 'Human-readable memo',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_related_order_id` (`related_order_id`),
    KEY `idx_type` (`type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Wallet ledger';

CREATE TABLE IF NOT EXISTS `t_order_download` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'Primary key',
    `order_id` BIGINT NOT NULL COMMENT 'Order id',
    `buyer_user_id` BIGINT NOT NULL COMMENT 'Buyer user id at download time',
    `downloaded_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Download time',
    `ip` VARCHAR(64) DEFAULT NULL COMMENT 'Client IP',
    `user_agent` VARCHAR(255) DEFAULT NULL COMMENT 'Client user agent',
    PRIMARY KEY (`id`),
    KEY `idx_order_id` (`order_id`),
    KEY `idx_buyer_user_id` (`buyer_user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Order download audit';
