-- Deep Flow 초기 스키마 (Hibernate validate 기준)

CREATE TABLE IF NOT EXISTS `achievement` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `created_at` datetime(6) DEFAULT NULL,
    `updated_at` datetime(6) DEFAULT NULL,
    `category` enum('DAILY_INTENSITY','DEEP_DIVE','FIRST_STEP','GROWTH_RING','HIDDEN','PATTERN','SESSION_COUNT','STREAK','TIME_ZONE','VETERAN','VISUAL','WRITER') COLLATE utf8mb4_unicode_ci NOT NULL,
    `code` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
    `description` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
    `grade` int NOT NULL,
    `hidden` bit(1) NOT NULL,
    `name` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_achievement_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `users` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `created_at` datetime(6) DEFAULT NULL,
    `updated_at` datetime(6) DEFAULT NULL,
    `last_login_at` datetime(6) DEFAULT NULL,
    `name` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
    `password` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
    `refresh_token` text COLLATE utf8mb4_unicode_ci,
    `role` enum('ADMIN','USER') COLLATE utf8mb4_unicode_ci NOT NULL,
    `username` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
    `display_achievement_id` bigint DEFAULT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_users_username` (`username`),
    KEY `idx_users_display_achievement_id` (`display_achievement_id`),
    CONSTRAINT `fk_users_display_achievement` FOREIGN KEY (`display_achievement_id`) REFERENCES `achievement` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `focus_log` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `created_at` datetime(6) DEFAULT NULL,
    `updated_at` datetime(6) DEFAULT NULL,
    `content` longtext COLLATE utf8mb4_unicode_ci,
    `summary` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
    `title` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
    PRIMARY KEY (`id`),
    FULLTEXT KEY `ft_focus_log_title_summary` (`title`, `summary`) WITH PARSER `ngram`
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `focus_log_image` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `created_at` datetime(6) DEFAULT NULL,
    `updated_at` datetime(6) DEFAULT NULL,
    `image_url` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
    `order_index` int NOT NULL,
    `focus_log_id` bigint DEFAULT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_focus_log_image_log_order` (`focus_log_id`, `order_index`),
    CONSTRAINT `fk_focus_log_image_log` FOREIGN KEY (`focus_log_id`) REFERENCES `focus_log` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `focus_session` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `created_at` datetime(6) DEFAULT NULL,
    `updated_at` datetime(6) DEFAULT NULL,
    `deleted_at` datetime(6) DEFAULT NULL,
    `duration_seconds` bigint DEFAULT NULL,
    `end_time` datetime(6) DEFAULT NULL,
    `shared_at` datetime(6) DEFAULT NULL,
    `shared_crew_id` bigint DEFAULT NULL,
    `start_time` datetime(6) NOT NULL,
    `status` enum('COMPLETED','ONGOING') COLLATE utf8mb4_unicode_ci NOT NULL,
    `focus_log_id` bigint DEFAULT NULL,
    `user_id` bigint NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_focus_session_focus_log_id` (`focus_log_id`),
    KEY `idx_focus_session_user_status` (`user_id`, `status`),
    KEY `idx_focus_session_user_id_desc` (`user_id`, `id` DESC),
    KEY `idx_focus_session_deleted_at` (`deleted_at`),
    KEY `idx_focus_session_shared_crew_at_id` (`shared_crew_id`, `shared_at` DESC, `id` DESC),
    CONSTRAINT `fk_focus_session_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
    CONSTRAINT `fk_focus_session_focus_log` FOREIGN KEY (`focus_log_id`) REFERENCES `focus_log` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `crew` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `created_at` datetime(6) DEFAULT NULL,
    `updated_at` datetime(6) DEFAULT NULL,
    `deleted_at` datetime(6) DEFAULT NULL,
    `description` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
    `invite_code` varchar(8) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
    `invite_code_expires_at` datetime(6) DEFAULT NULL,
    `max_members` int DEFAULT NULL,
    `name` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
    `owner_user_id` bigint NOT NULL,
    `visibility` enum('PRIVATE','PUBLIC') COLLATE utf8mb4_unicode_ci NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_crew_invite_code` (`invite_code`),
    KEY `idx_crew_invite_code` (`invite_code`),
    KEY `idx_crew_owner_id` (`owner_user_id`),
    KEY `idx_crew_visibility_name` (`visibility`, `name`),
    KEY `idx_crew_deleted_at` (`deleted_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `crew_member` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `created_at` datetime(6) DEFAULT NULL,
    `updated_at` datetime(6) DEFAULT NULL,
    `crew_id` bigint NOT NULL,
    `role` enum('MEMBER','OWNER') COLLATE utf8mb4_unicode_ci NOT NULL,
    `user_id` bigint NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_crew_member_crew_user` (`crew_id`, `user_id`),
    KEY `idx_crew_member_user_id` (`user_id`),
    KEY `idx_crew_member_crew_id` (`crew_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `daily_focus_stats` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `created_at` datetime(6) DEFAULT NULL,
    `updated_at` datetime(6) DEFAULT NULL,
    `date` date NOT NULL,
    `total_duration_seconds` bigint NOT NULL,
    `total_sessions` int NOT NULL,
    `user_id` bigint NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_daily_focus_stats_user_date` (`user_id`, `date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `outbox_event` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `created_at` datetime(6) DEFAULT NULL,
    `updated_at` datetime(6) DEFAULT NULL,
    `aggregate_id` bigint NOT NULL,
    `aggregate_type` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
    `event_type` varchar(40) COLLATE utf8mb4_unicode_ci NOT NULL,
    `last_error` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
    `payload` longtext COLLATE utf8mb4_unicode_ci NOT NULL,
    `processed_at` datetime(6) DEFAULT NULL,
    `retry_count` int NOT NULL,
    `status` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_outbox_event_status_created` (`status`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `session_comment` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `created_at` datetime(6) DEFAULT NULL,
    `updated_at` datetime(6) DEFAULT NULL,
    `block_id` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
    `content` text COLLATE utf8mb4_unicode_ci NOT NULL,
    `deleted_at` datetime(6) DEFAULT NULL,
    `edited` bit(1) NOT NULL,
    `parent_id` bigint DEFAULT NULL,
    `session_id` bigint NOT NULL,
    `user_id` bigint NOT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_session_comment_session_block` (`session_id`, `block_id`),
    KEY `idx_session_comment_parent` (`parent_id`),
    KEY `idx_session_comment_deleted_at` (`deleted_at`),
    KEY `idx_session_comment_user_id` (`user_id`),
    CONSTRAINT `fk_session_comment_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `comment_mention` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `created_at` datetime(6) DEFAULT NULL,
    `updated_at` datetime(6) DEFAULT NULL,
    `comment_id` bigint NOT NULL,
    `read_at` datetime(6) DEFAULT NULL,
    `user_id` bigint NOT NULL,
    PRIMARY KEY (`id`),
    KEY `idx_comment_mention_user_unread` (`user_id`, `read_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `session_reaction` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `created_at` datetime(6) DEFAULT NULL,
    `updated_at` datetime(6) DEFAULT NULL,
    `emoji` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL,
    `session_id` bigint NOT NULL,
    `user_id` bigint NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_session_reaction` (`session_id`, `user_id`, `emoji`),
    KEY `idx_session_reaction_session` (`session_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `session_tag` (
    `session_id` bigint NOT NULL,
    `tag` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL,
    `created_at` datetime(6) DEFAULT NULL,
    `updated_at` datetime(6) DEFAULT NULL,
    PRIMARY KEY (`session_id`, `tag`),
    KEY `idx_session_tag_tag` (`tag`),
    FULLTEXT KEY `ft_session_tag_tag` (`tag`) WITH PARSER `ngram`
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `user_achievement` (
    `id` bigint NOT NULL AUTO_INCREMENT,
    `created_at` datetime(6) DEFAULT NULL,
    `updated_at` datetime(6) DEFAULT NULL,
    `achieved_at` datetime(6) DEFAULT NULL,
    `achievement_id` bigint NOT NULL,
    `user_id` bigint NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_achievement` (`user_id`, `achievement_id`),
    KEY `idx_user_achievement_user` (`user_id`),
    KEY `idx_user_achievement_achievement` (`achievement_id`),
    CONSTRAINT `fk_user_achievement_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
    CONSTRAINT `fk_user_achievement_achievement` FOREIGN KEY (`achievement_id`) REFERENCES `achievement` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
