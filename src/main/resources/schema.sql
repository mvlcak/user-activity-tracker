CREATE TABLE IF NOT EXISTS users
(
    user_id
    VARCHAR
(
    64
) PRIMARY KEY,
    logged_in BOOLEAN NOT NULL DEFAULT FALSE
    );

CREATE TABLE IF NOT EXISTS data_modifications
(
    id
    BIGINT
    AUTO_INCREMENT
    PRIMARY
    KEY,
    user_id
    VARCHAR
(
    64
) NOT NULL REFERENCES users
(
    user_id
)
    );