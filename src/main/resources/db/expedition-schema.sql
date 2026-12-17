CREATE TABLE IF NOT EXISTS expedition_run (
    id                BIGINT NOT NULL AUTO_INCREMENT,
    user_id           BIGINT NOT NULL,
    client_run_id     VARCHAR(64) NOT NULL,
    cleared           INT NOT NULL,
    victory           TINYINT(1) NOT NULL,
    hp_remaining      INT NOT NULL,
    questions         INT NOT NULL,
    first_try_correct INT NOT NULL,
    words_reviewed    INT NOT NULL,
    max_combo         INT NOT NULL,
    completed_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_expedition_user_client (user_id, client_run_id),
    KEY idx_expedition_user_completed (user_id, completed_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
