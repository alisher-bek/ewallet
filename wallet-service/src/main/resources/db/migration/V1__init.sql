CREATE TABLE wallets (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL UNIQUE,
    balance         BIGINT NOT NULL DEFAULT 0 CHECK (balance >= 0),
    created_at      TIMESTAMP NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE wallet_transactions (
    id                  BIGSERIAL PRIMARY KEY,
    wallet_id           BIGINT NOT NULL REFERENCES wallets(id),
    type                VARCHAR(20) NOT NULL CHECK (type IN ('TOPUP', 'TRANSFER_OUT', 'TRANSFER_IN')),
    amount              BIGINT NOT NULL CHECK (amount > 0),
    balance_after       BIGINT NOT NULL CHECK (balance_after >= 0),
    related_wallet_id   BIGINT,
    description         VARCHAR(255),
    created_at          TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_wallet_transactions_wallet_id ON wallet_transactions(wallet_id);
CREATE INDEX idx_wallet_transactions_created_at ON wallet_transactions(created_at);

CREATE TABLE idempotency_keys (
    id                  BIGSERIAL PRIMARY KEY,
    idempotency_key     VARCHAR(255) NOT NULL,
    endpoint            VARCHAR(100) NOT NULL,
    user_id             BIGINT NOT NULL,
    request_hash        VARCHAR(64) NOT NULL,
    response_status     INT,
    response_body       TEXT,
    created_at          TIMESTAMP NOT NULL DEFAULT now(),

    CONSTRAINT uq_idempotency_user_endpoint_key
    UNIQUE (user_id, endpoint, idempotency_key)
);

CREATE INDEX idx_idempotency_keys_user_id ON idempotency_keys(user_id);
