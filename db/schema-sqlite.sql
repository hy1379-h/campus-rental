CREATE TABLE IF NOT EXISTS users (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    username      TEXT    NOT NULL UNIQUE,
    password      TEXT    NOT NULL,
    real_name     TEXT    NOT NULL,
    student_no    TEXT,
    role          TEXT    NOT NULL DEFAULT 'STUDENT',
    credit_score  INTEGER NOT NULL DEFAULT 100,
    created_at    TEXT    NOT NULL
);

CREATE TABLE IF NOT EXISTS items (
    id                 INTEGER PRIMARY KEY AUTOINCREMENT,
    owner_id           INTEGER NOT NULL,
    title              TEXT    NOT NULL,
    category           TEXT    NOT NULL,
    description        TEXT,
    value_cents        INTEGER NOT NULL DEFAULT 0,
    deposit_cents      INTEGER NOT NULL DEFAULT 0,
    price_per_day_cents INTEGER NOT NULL DEFAULT 0,
    min_days           INTEGER NOT NULL DEFAULT 1,
    max_days           INTEGER NOT NULL DEFAULT 30,
    advance_days       INTEGER NOT NULL DEFAULT 30,
    cover_emoji        TEXT,
    cover_color        TEXT,
    status             TEXT    NOT NULL DEFAULT 'ON_SHELF',
    rent_count         INTEGER NOT NULL DEFAULT 0,
    rating_sum         INTEGER NOT NULL DEFAULT 0,
    rating_count       INTEGER NOT NULL DEFAULT 0,
    flaws_note         TEXT,
    purchase_cents     INTEGER NOT NULL DEFAULT 0,
    purchased_at       TEXT,
  maintain_cents     INTEGER NOT NULL DEFAULT 0,
  model3d_status     TEXT    NOT NULL DEFAULT 'NONE',
  model3d_file       TEXT,
  created_at         TEXT    NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_items_owner ON items(owner_id);
CREATE INDEX IF NOT EXISTS idx_items_status ON items(status);

CREATE TABLE IF NOT EXISTS item_accessories (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    item_id       INTEGER NOT NULL,
    name          TEXT    NOT NULL,
    penalty_cents INTEGER NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_acc_item ON item_accessories(item_id);

CREATE TABLE IF NOT EXISTS availability_blocks (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    item_id    INTEGER NOT NULL,
    start_date TEXT    NOT NULL,
    end_date   TEXT    NOT NULL,
    kind       TEXT    NOT NULL,
    order_id   INTEGER,
    note       TEXT
);
CREATE INDEX IF NOT EXISTS idx_block_item ON availability_blocks(item_id, start_date, end_date);

CREATE TABLE IF NOT EXISTS orders (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    order_no       TEXT    NOT NULL UNIQUE,
    item_id        INTEGER NOT NULL,
    renter_id      INTEGER NOT NULL,
    owner_id       INTEGER NOT NULL,
    start_date     TEXT    NOT NULL,
    end_date       TEXT    NOT NULL,
    days           INTEGER NOT NULL,
    rent_cents     INTEGER NOT NULL,
    deposit_cents  INTEGER NOT NULL,
    deposit_frozen INTEGER NOT NULL DEFAULT 0,
    credit_used_cents INTEGER NOT NULL DEFAULT 0,
    deposit_status TEXT    NOT NULL DEFAULT 'UNPAID',
    status         TEXT    NOT NULL,
    paid_at        TEXT,
    pay_method     TEXT,
    pay_txn        TEXT,
    handover_json  TEXT,
    created_at     TEXT    NOT NULL,
    updated_at     TEXT    NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_orders_renter ON orders(renter_id);
CREATE INDEX IF NOT EXISTS idx_orders_owner ON orders(owner_id);
CREATE INDEX IF NOT EXISTS idx_orders_status ON orders(status);

CREATE TABLE IF NOT EXISTS order_logs (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    order_id    INTEGER NOT NULL,
    from_status TEXT,
    to_status   TEXT NOT NULL,
    actor_id    INTEGER,
    note        TEXT,
    created_at  TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_log_order ON order_logs(order_id);

CREATE TABLE IF NOT EXISTS item_photos (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    item_id    INTEGER NOT NULL,
    file_name  TEXT    NOT NULL,
    sort_no    INTEGER NOT NULL DEFAULT 0,
    created_at TEXT    NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_itemphoto ON item_photos(item_id, sort_no);

CREATE TABLE IF NOT EXISTS deposit_accounts (
    user_id           INTEGER PRIMARY KEY,
    available_cents   INTEGER NOT NULL DEFAULT 0,
    frozen_cents      INTEGER NOT NULL DEFAULT 0,
    credit_used_cents INTEGER NOT NULL DEFAULT 0,
    total_in_cents    INTEGER NOT NULL DEFAULT 0,
    total_out_cents   INTEGER NOT NULL DEFAULT 0,
    updated_at        TEXT    NOT NULL
);

CREATE TABLE IF NOT EXISTS deposit_txns (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id      INTEGER NOT NULL,
    type         TEXT    NOT NULL,
    amount_cents INTEGER NOT NULL,
    order_id     INTEGER,
    txn_no       TEXT,
    note         TEXT,
    created_at   TEXT    NOT NULL
);

CREATE UNIQUE INDEX IF NOT EXISTS idx_deposit_txns_txn ON deposit_txns(txn_no);
CREATE INDEX IF NOT EXISTS idx_txn_user ON deposit_txns(user_id, created_at);
CREATE INDEX IF NOT EXISTS idx_txn_order ON deposit_txns(order_id);

CREATE TABLE IF NOT EXISTS order_photos (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    order_id       INTEGER NOT NULL,
    stage          TEXT    NOT NULL,
    uploader_id    INTEGER NOT NULL,
    file_name      TEXT    NOT NULL,
    sha256         TEXT,
    accessory_name TEXT,
    created_at     TEXT    NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_photo_order ON order_photos(order_id, stage);

CREATE TABLE IF NOT EXISTS credit_events (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id      INTEGER NOT NULL,
    delta        INTEGER NOT NULL,
    reason       TEXT    NOT NULL,
    ref_order_id INTEGER,
    created_at   TEXT    NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_credit_user ON credit_events(user_id);

CREATE TABLE IF NOT EXISTS debts (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    order_id     INTEGER NOT NULL,
    user_id      INTEGER NOT NULL,
    amount_cents INTEGER NOT NULL,
    status       TEXT    NOT NULL DEFAULT 'OPEN',
    note         TEXT,
    created_at   TEXT    NOT NULL,
    paid_at      TEXT
);
CREATE INDEX IF NOT EXISTS idx_debts_order ON debts(order_id);
CREATE INDEX IF NOT EXISTS idx_debts_user ON debts(user_id);

CREATE TABLE IF NOT EXISTS claims (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    order_id        INTEGER NOT NULL,
    claimant_id     INTEGER NOT NULL,
    type            TEXT    NOT NULL DEFAULT 'DAMAGE',
    reason          TEXT    NOT NULL,
    amount_cents    INTEGER NOT NULL,
    recovered_cents INTEGER NOT NULL DEFAULT 0,
    status          TEXT    NOT NULL DEFAULT 'OPEN',
    resolution      TEXT,
    created_at      TEXT    NOT NULL,
    resolved_at     TEXT
);
CREATE INDEX IF NOT EXISTS idx_claims_order ON claims(order_id);

CREATE TABLE IF NOT EXISTS disputes (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    order_id    INTEGER NOT NULL,
    renter_id   INTEGER NOT NULL,
    reason      TEXT    NOT NULL,
    evidence    TEXT,
    status      TEXT    NOT NULL DEFAULT 'OPEN',
    resolution  TEXT,
    created_at  TEXT    NOT NULL,
    resolved_at TEXT
);
CREATE INDEX IF NOT EXISTS idx_disputes_order ON disputes(order_id);
CREATE INDEX IF NOT EXISTS idx_disputes_status ON disputes(status);

CREATE TABLE IF NOT EXISTS reviews (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    order_id     INTEGER NOT NULL,
    from_user_id INTEGER NOT NULL,
    target_type  TEXT    NOT NULL,
    target_id    INTEGER NOT NULL,
    rating       INTEGER NOT NULL,
    comment      TEXT,
    created_at   TEXT    NOT NULL
);

CREATE TABLE IF NOT EXISTS user_events (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id    INTEGER NOT NULL,
    type       TEXT    NOT NULL,
    item_id    INTEGER,
    category   TEXT,
    keyword    TEXT,
    dwell_ms   INTEGER NOT NULL DEFAULT 0,
    created_at TEXT    NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_events_user ON user_events(user_id, created_at);
CREATE INDEX IF NOT EXISTS idx_events_type ON user_events(type, created_at);

CREATE TABLE IF NOT EXISTS audit_logs (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    actor_id       INTEGER,
    actor_username TEXT,
    actor_name     TEXT,
    action         TEXT    NOT NULL,
    target_type    TEXT,
    target_id      INTEGER,
    detail         TEXT,
    ip             TEXT,
    created_at     TEXT    NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_audit_created ON audit_logs(created_at);
CREATE INDEX IF NOT EXISTS idx_audit_action ON audit_logs(action, created_at);
CREATE INDEX IF NOT EXISTS idx_audit_actor ON audit_logs(actor_id, created_at);
