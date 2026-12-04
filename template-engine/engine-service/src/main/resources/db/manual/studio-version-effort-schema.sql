-- 启用版本耗时采集前，在目标 MySQL 8.0.16+ 实例手工执行。
CREATE TABLE `base`.`studio_version_effort` (
    id BIGINT NOT NULL AUTO_INCREMENT,
    application_id VARCHAR(128) NOT NULL,
    version_key VARCHAR(255) NOT NULL,
    release_type VARCHAR(16) NOT NULL,
    studio_person_days DECIMAL(10,1) NOT NULL,
    baseline_person_days DECIMAL(10,1) NOT NULL,
    baseline_method VARCHAR(16) NOT NULL,
    published_at DATETIME(3) NOT NULL,
    received_at DATETIME(3) NOT NULL DEFAULT (DATE_ADD(UTC_TIMESTAMP(3), INTERVAL 8 HOUR)),
    PRIMARY KEY (id),
    UNIQUE KEY uk_effort_application_version (application_id, version_key),
    CONSTRAINT chk_effort_release_type CHECK (release_type IN ('initial', 'iteration')),
    CONSTRAINT chk_effort_baseline_method CHECK (baseline_method IN ('traditional', 'low_code')),
    CONSTRAINT chk_effort_studio_days CHECK (studio_person_days >= 0.5 AND MOD(studio_person_days * 10, 5) = 0),
    CONSTRAINT chk_effort_baseline_days CHECK (baseline_person_days >= 0.5 AND MOD(baseline_person_days * 10, 5) = 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin;
