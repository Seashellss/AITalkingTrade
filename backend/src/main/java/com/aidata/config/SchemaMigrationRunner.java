package com.aidata.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class SchemaMigrationRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SchemaMigrationRunner.class);

    private final JdbcTemplate jdbcTemplate;

    public SchemaMigrationRunner(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        ensureTable(
                "t_listing",
                "CREATE TABLE IF NOT EXISTS `t_listing` (" +
                        "`id` BIGINT NOT NULL AUTO_INCREMENT," +
                        "`conversation_id` BIGINT NOT NULL," +
                        "`seller_user_id` BIGINT NOT NULL," +
                        "`title` VARCHAR(160) DEFAULT NULL," +
                        "`summary` TEXT," +
                        "`category` VARCHAR(64) DEFAULT NULL," +
                        "`tags` VARCHAR(255) DEFAULT NULL," +
                        "`use_case` VARCHAR(255) DEFAULT NULL," +
                        "`delivery_format` VARCHAR(32) NOT NULL DEFAULT 'JSONL'," +
                        "`ask_price` DECIMAL(10,2) NOT NULL DEFAULT '0.00'," +
                        "`quality_score` DECIMAL(5,2) DEFAULT NULL," +
                        "`round_count` INT NOT NULL DEFAULT '0'," +
                        "`intent_count` INT NOT NULL DEFAULT '0'," +
                        "`status` TINYINT NOT NULL DEFAULT '1'," +
                        "`published_at` DATETIME DEFAULT NULL," +
                        "`last_inquired_at` DATETIME DEFAULT NULL," +
                        "`created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP," +
                        "`updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP," +
                        "`deleted` TINYINT NOT NULL DEFAULT '0'," +
                        "PRIMARY KEY (`id`)," +
                        "UNIQUE KEY `uk_conversation_id` (`conversation_id`)," +
                        "KEY `idx_seller_user_id` (`seller_user_id`)," +
                        "KEY `idx_status` (`status`)" +
                        ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Marketplace listings'"
        );
        ensureTable(
                "t_purchase_intent",
                "CREATE TABLE IF NOT EXISTS `t_purchase_intent` (" +
                        "`id` BIGINT NOT NULL AUTO_INCREMENT," +
                        "`listing_id` BIGINT NOT NULL," +
                        "`conversation_id` BIGINT NOT NULL," +
                        "`seller_user_id` BIGINT NOT NULL," +
                        "`buyer_name` VARCHAR(80) NOT NULL," +
                        "`buyer_email` VARCHAR(160) NOT NULL," +
                        "`buyer_org` VARCHAR(160) DEFAULT NULL," +
                        "`use_case` VARCHAR(255) DEFAULT NULL," +
                        "`message` TEXT," +
                        "`status` TINYINT NOT NULL DEFAULT '0'," +
                        "`created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP," +
                        "`updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP," +
                        "`deleted` TINYINT NOT NULL DEFAULT '0'," +
                        "PRIMARY KEY (`id`)," +
                        "KEY `idx_listing_id` (`listing_id`)," +
                        "KEY `idx_seller_user_id` (`seller_user_id`)," +
                        "KEY `idx_status` (`status`)" +
                        ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Buyer purchase intents'"
        );

        ensureTable(
                "t_order",
                "CREATE TABLE IF NOT EXISTS `t_order` (" +
                        "`id` BIGINT NOT NULL AUTO_INCREMENT," +
                        "`buyer_user_id` BIGINT NOT NULL," +
                        "`status` TINYINT NOT NULL DEFAULT '0'," +
                        "`total_amount` DECIMAL(10,2) NOT NULL DEFAULT '0.00'," +
                        "`currency` VARCHAR(8) NOT NULL DEFAULT 'CNY'," +
                        "`payment_provider` VARCHAR(32) DEFAULT NULL," +
                        "`payment_no` VARCHAR(96) DEFAULT NULL," +
                        "`paid_at` DATETIME DEFAULT NULL," +
                        "`expires_at` DATETIME DEFAULT NULL," +
                        "`created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP," +
                        "`updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP," +
                        "`deleted` TINYINT NOT NULL DEFAULT '0'," +
                        "PRIMARY KEY (`id`)," +
                        "UNIQUE KEY `uk_payment_no` (`payment_no`)," +
                        "KEY `idx_buyer_user_id` (`buyer_user_id`)," +
                        "KEY `idx_status` (`status`)," +
                        "KEY `idx_expires_at` (`expires_at`)" +
                        ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Marketplace order'"
        );
        ensureTable(
                "t_order_item",
                "CREATE TABLE IF NOT EXISTS `t_order_item` (" +
                        "`id` BIGINT NOT NULL AUTO_INCREMENT," +
                        "`order_id` BIGINT NOT NULL," +
                        "`listing_id` BIGINT NOT NULL," +
                        "`conversation_id` BIGINT NOT NULL," +
                        "`seller_user_id` BIGINT NOT NULL," +
                        "`title_snapshot` VARCHAR(160) DEFAULT NULL," +
                        "`unit_price` DECIMAL(10,2) NOT NULL DEFAULT '0.00'," +
                        "`platform_fee` DECIMAL(10,2) NOT NULL DEFAULT '0.00'," +
                        "`seller_amount` DECIMAL(10,2) NOT NULL DEFAULT '0.00'," +
                        "`created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP," +
                        "PRIMARY KEY (`id`)," +
                        "KEY `idx_order_id` (`order_id`)," +
                        "KEY `idx_seller_user_id` (`seller_user_id`)," +
                        "KEY `idx_listing_id` (`listing_id`)" +
                        ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Line item snapshot for an order'"
        );
        ensureTable(
                "t_wallet_transaction",
                "CREATE TABLE IF NOT EXISTS `t_wallet_transaction` (" +
                        "`id` BIGINT NOT NULL AUTO_INCREMENT," +
                        "`user_id` BIGINT NOT NULL," +
                        "`type` TINYINT NOT NULL," +
                        "`amount` DECIMAL(10,2) NOT NULL," +
                        "`balance_after` DECIMAL(10,2) NOT NULL DEFAULT '0.00'," +
                        "`related_order_id` BIGINT DEFAULT NULL," +
                        "`related_listing_id` BIGINT DEFAULT NULL," +
                        "`memo` VARCHAR(255) DEFAULT NULL," +
                        "`created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP," +
                        "PRIMARY KEY (`id`)," +
                        "KEY `idx_user_id` (`user_id`)," +
                        "KEY `idx_related_order_id` (`related_order_id`)," +
                        "KEY `idx_type` (`type`)" +
                        ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Wallet ledger'"
        );
        ensureTable(
                "t_order_download",
                "CREATE TABLE IF NOT EXISTS `t_order_download` (" +
                        "`id` BIGINT NOT NULL AUTO_INCREMENT," +
                        "`order_id` BIGINT NOT NULL," +
                        "`buyer_user_id` BIGINT NOT NULL," +
                        "`downloaded_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP," +
                        "`ip` VARCHAR(64) DEFAULT NULL," +
                        "`user_agent` VARCHAR(255) DEFAULT NULL," +
                        "PRIMARY KEY (`id`)," +
                        "KEY `idx_order_id` (`order_id`)," +
                        "KEY `idx_buyer_user_id` (`buyer_user_id`)" +
                        ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Order download audit'"
        );

        ensureColumn(
                "t_conversation",
                "authorized_for_sale",
                "ALTER TABLE `t_conversation` ADD COLUMN authorized_for_sale TINYINT NOT NULL DEFAULT 0 COMMENT '是否授权用于数据集出售' AFTER is_desensitized"
        );
        ensureColumn(
                "t_conversation",
                "authorized_at",
                "ALTER TABLE `t_conversation` ADD COLUMN authorized_at DATETIME NULL COMMENT '授权出售时间' AFTER authorized_for_sale"
        );
        ensureColumn(
                "t_conversation",
                "last_exported_at",
                "ALTER TABLE `t_conversation` ADD COLUMN last_exported_at DATETIME NULL COMMENT '最近导出时间' AFTER authorized_at"
        );

        ensureColumn(
                "t_user",
                "account",
                "ALTER TABLE `t_user` ADD COLUMN account VARCHAR(64) NULL COMMENT 'Web 登录账号' AFTER unionid"
        );
        ensureColumn(
                "t_user",
                "password_hash",
                "ALTER TABLE `t_user` ADD COLUMN password_hash VARCHAR(255) NULL COMMENT '登录密码哈希' AFTER account"
        );
        ensureColumn(
                "t_user",
                "last_login_at",
                "ALTER TABLE `t_user` ADD COLUMN last_login_at DATETIME NULL COMMENT '最近登录时间' AFTER status"
        );
        ensureUniqueIndex(
                "t_user",
                "uk_account",
                "CREATE UNIQUE INDEX uk_account ON `t_user`(account)"
        );
    }

    private void ensureTable(String tableName, String createTableSql) {
        if (tableExists(tableName)) {
            return;
        }
        jdbcTemplate.execute(createTableSql);
        log.info("Created table '{}'.", tableName);
    }

    private void ensureColumn(String tableName, String columnName, String alterSql) {
        if (!tableExists(tableName)) {
            log.warn("Skip column check because table '{}' does not exist yet.", tableName);
            return;
        }

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.COLUMNS " +
                        "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?",
                Integer.class,
                tableName,
                columnName
        );

        if (count != null && count == 0) {
            jdbcTemplate.execute(alterSql);
            log.info("Added column '{}.{}'.", tableName, columnName);
        }
    }

    private void ensureUniqueIndex(String tableName, String indexName, String createIndexSql) {
        if (!tableExists(tableName)) {
            log.warn("Skip index check because table '{}' does not exist yet.", tableName);
            return;
        }

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.STATISTICS " +
                        "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND INDEX_NAME = ?",
                Integer.class,
                tableName,
                indexName
        );

        if (count != null && count == 0) {
            jdbcTemplate.execute(createIndexSql);
            log.info("Added index '{}.{}'.", tableName, indexName);
        }
    }

    private boolean tableExists(String tableName) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.TABLES " +
                        "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ?",
                Integer.class,
                tableName
        );
        return count != null && count > 0;
    }
}
