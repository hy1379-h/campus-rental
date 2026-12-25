CREATE DATABASE IF NOT EXISTS campus_rental
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;

USE campus_rental;

CREATE TABLE IF NOT EXISTS users (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    username      VARCHAR(50)  NOT NULL,
    password      VARCHAR(128) NOT NULL COMMENT 'sha256 摘要',
    real_name     VARCHAR(50)  NOT NULL,
    student_no    VARCHAR(30)  DEFAULT NULL,
    role          VARCHAR(20)  NOT NULL DEFAULT 'STUDENT' COMMENT 'STUDENT / ADMIN',
    credit_score  INT          NOT NULL DEFAULT 100,
    created_at    DATETIME     NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户';

CREATE TABLE IF NOT EXISTS items (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    owner_id            BIGINT       NOT NULL,
    title               VARCHAR(80)  NOT NULL,
    category            VARCHAR(30)  NOT NULL,
    description         VARCHAR(600) DEFAULT NULL,
    value_cents         INT          NOT NULL DEFAULT 0   COMMENT '物品估值（分），丢失按折旧后价值赔',
    deposit_cents       INT          NOT NULL DEFAULT 0   COMMENT '押金（分）',
    price_per_day_cents INT          NOT NULL DEFAULT 0   COMMENT '日租金（分）',
    min_days            INT          NOT NULL DEFAULT 1,
    max_days            INT          NOT NULL DEFAULT 30,
    advance_days        INT          NOT NULL DEFAULT 30  COMMENT '最多提前预约天数',
    cover_emoji         VARCHAR(8)   DEFAULT NULL,
    cover_color         VARCHAR(16)  DEFAULT NULL,
    status              VARCHAR(20)  NOT NULL DEFAULT 'ON_SHELF' COMMENT 'ON_SHELF / OFF_SHELF / AUDITING',
    rent_count          INT          NOT NULL DEFAULT 0,
    rating_sum          INT          NOT NULL DEFAULT 0,
    rating_count INT NOT NULL DEFAULT 0,
    flaws_note   TEXT         DEFAULT NULL,
    purchase_cents INT       NOT NULL DEFAULT 0 COMMENT '买入价',
    purchased_at   DATE      DEFAULT NULL COMMENT '购买日期',
  maintain_cents INT       NOT NULL DEFAULT 0 COMMENT '年维护成本',
  model3d_status VARCHAR(20) NOT NULL DEFAULT 'NONE' COMMENT 'NONE/GENERATING/READY/FAILED/DEMO',
  model3d_file   VARCHAR(120) DEFAULT NULL COMMENT '生成的 GLB 文件名（data/models 下）',
  created_at          DATETIME     NOT NULL,
    PRIMARY KEY (id),
    KEY idx_items_owner (owner_id),
    KEY idx_items_status (status),
    KEY idx_items_category (category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='物品';

CREATE TABLE IF NOT EXISTS item_accessories (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    item_id       BIGINT       NOT NULL,
    name          VARCHAR(60)  NOT NULL,
    penalty_cents INT          NOT NULL DEFAULT 0 COMMENT '缺件赔偿（分）',
    PRIMARY KEY (id),
    KEY idx_acc_item (item_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='配件清单';

CREATE TABLE IF NOT EXISTS availability_blocks (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    item_id    BIGINT      NOT NULL,
    start_date DATE        NOT NULL,
    end_date   DATE        NOT NULL,
    kind       VARCHAR(16) NOT NULL COMMENT 'RENTED 已租 / BLOCKED 主人自用',
    order_id   BIGINT      DEFAULT NULL,
    note       VARCHAR(200) DEFAULT NULL,
    PRIMARY KEY (id),
    KEY idx_block_item (item_id, start_date, end_date),
    KEY idx_block_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='物品档期占用';

CREATE TABLE IF NOT EXISTS orders (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    order_no       VARCHAR(32)  NOT NULL,
    item_id        BIGINT       NOT NULL,
    renter_id      BIGINT       NOT NULL,
    owner_id       BIGINT       NOT NULL,
    start_date     DATE         NOT NULL,
    end_date       DATE         NOT NULL,
    days           INT          NOT NULL,
    rent_cents     INT          NOT NULL,
    deposit_cents  INT          NOT NULL,
    deposit_frozen INT          NOT NULL DEFAULT 0 COMMENT '实际已缴押金，免押为 0',
    credit_used_cents INT       NOT NULL DEFAULT 0 COMMENT '本单占用的授信额度',
    deposit_status VARCHAR(16)  NOT NULL DEFAULT 'UNPAID' COMMENT 'UNPAID / FROZEN / RELEASED / DEDUCTED',
    status         VARCHAR(24)  NOT NULL,
    paid_at        DATETIME     DEFAULT NULL COMMENT '押金缴纳时间',
    pay_method     VARCHAR(16)  DEFAULT NULL COMMENT 'WECHAT / ALIPAY / CASH',
    pay_txn        VARCHAR(64)  DEFAULT NULL COMMENT '转账单号',
    handover_json  VARCHAR(600) DEFAULT NULL COMMENT '取件时勾选的配件快照',
    created_at     DATETIME     NOT NULL,
    updated_at     DATETIME     NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_orders_no (order_no),
    KEY idx_orders_renter (renter_id),
    KEY idx_orders_owner (owner_id),
    KEY idx_orders_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='租借订单';

CREATE TABLE IF NOT EXISTS order_logs (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    order_id    BIGINT       NOT NULL,
    from_status VARCHAR(24)  DEFAULT NULL,
    to_status   VARCHAR(24)  NOT NULL,
    actor_id    BIGINT       DEFAULT NULL,
    note        VARCHAR(400) DEFAULT NULL,
    created_at  DATETIME     NOT NULL,
    PRIMARY KEY (id),
    KEY idx_log_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单状态流转日志';

CREATE TABLE IF NOT EXISTS item_photos (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    item_id    BIGINT       NOT NULL,
    file_name  VARCHAR(120) NOT NULL,
    sort_no    INT          NOT NULL DEFAULT 0,
    created_at DATETIME     NOT NULL,
    PRIMARY KEY (id),
    KEY idx_itemphoto (item_id, sort_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='物品实拍图';

CREATE TABLE IF NOT EXISTS deposit_accounts (
    user_id           BIGINT   NOT NULL,
    available_cents   INT      NOT NULL DEFAULT 0 COMMENT '可用余额',
    frozen_cents      INT      NOT NULL DEFAULT 0 COMMENT '被订单冻结的部分',
    credit_used_cents INT      NOT NULL DEFAULT 0 COMMENT '已占用的授信额度',
    total_in_cents    INT      NOT NULL DEFAULT 0 COMMENT '累计充值',
    total_out_cents   INT      NOT NULL DEFAULT 0 COMMENT '累计提现',
    updated_at        DATETIME NOT NULL,
    PRIMARY KEY (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='保证金账户';

CREATE TABLE IF NOT EXISTS deposit_txns (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    user_id      BIGINT       NOT NULL,
    type         VARCHAR(16)  NOT NULL COMMENT 'DEPOSIT / WITHDRAW / HOLD / UNFREEZE / DEDUCT',
    amount_cents INT          NOT NULL,
    order_id     BIGINT       DEFAULT NULL,
    txn_no       VARCHAR(64)  DEFAULT NULL COMMENT '外部支付单号，唯一',
    note         VARCHAR(200) DEFAULT NULL,
    created_at   DATETIME     NOT NULL,
    PRIMARY KEY (id),
    KEY idx_txn_user (user_id, created_at),
    KEY idx_txn_order (order_id),
    UNIQUE KEY uk_txn_no (txn_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='保证金流水';

CREATE TABLE IF NOT EXISTS order_photos (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    order_id       BIGINT       NOT NULL,
    stage          VARCHAR(16)  NOT NULL COMMENT 'HANDOVER / PICKUP / RETURN / RECEIVE',
    uploader_id    BIGINT       NOT NULL,
    file_name      VARCHAR(120) NOT NULL,
    sha256         VARCHAR(64)  DEFAULT NULL,
    accessory_name VARCHAR(60)  DEFAULT NULL,
    created_at     DATETIME     NOT NULL,
    PRIMARY KEY (id),
    KEY idx_photo_order (order_id, stage)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='交接照片';

CREATE TABLE IF NOT EXISTS credit_events (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    user_id      BIGINT       NOT NULL,
    delta        INT          NOT NULL,
    reason       VARCHAR(120) NOT NULL,
    ref_order_id BIGINT       DEFAULT NULL,
    created_at   DATETIME     NOT NULL,
    PRIMARY KEY (id),
    KEY idx_credit_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='信用分变更流水';

CREATE TABLE IF NOT EXISTS debts (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    order_id     BIGINT       NOT NULL,
    user_id      BIGINT       NOT NULL COMMENT '欠款人（租客）',
    amount_cents INT          NOT NULL,
    status       VARCHAR(16)  NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN / PAID',
    note         VARCHAR(200) DEFAULT NULL,
    created_at   DATETIME     NOT NULL,
    paid_at      DATETIME     DEFAULT NULL,
    PRIMARY KEY (id),
    KEY idx_debts_order (order_id),
    KEY idx_debts_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='追偿单';

CREATE TABLE IF NOT EXISTS claims (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    order_id        BIGINT       NOT NULL,
    claimant_id     BIGINT       NOT NULL,
    type            VARCHAR(16)  NOT NULL DEFAULT 'DAMAGE' COMMENT 'DAMAGE / LOST',
    reason          VARCHAR(300) NOT NULL,
    amount_cents    INT          NOT NULL,
    recovered_cents INT          NOT NULL DEFAULT 0 COMMENT '其中从押金扣到的金额',
    status          VARCHAR(16)  NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN / APPROVED / REJECTED',
    resolution      VARCHAR(300) DEFAULT NULL,
    created_at      DATETIME     NOT NULL,
    resolved_at     DATETIME     DEFAULT NULL,
    PRIMARY KEY (id),
    KEY idx_claims_order (order_id),
    KEY idx_claims_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='理赔单';

CREATE TABLE IF NOT EXISTS disputes (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    order_id    BIGINT       NOT NULL,
    renter_id   BIGINT       NOT NULL,
    reason      VARCHAR(300) NOT NULL,
    evidence    VARCHAR(300) DEFAULT NULL,
    status      VARCHAR(16)  NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN / UPHELD / REJECTED',
    resolution  VARCHAR(300) DEFAULT NULL,
    created_at  DATETIME     NOT NULL,
    resolved_at DATETIME     DEFAULT NULL,
    PRIMARY KEY (id),
    KEY idx_disputes_order (order_id),
    KEY idx_disputes_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='描述不符申诉';

CREATE TABLE IF NOT EXISTS reviews (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    order_id     BIGINT      NOT NULL,
    from_user_id BIGINT      NOT NULL,
    target_type  VARCHAR(16) NOT NULL COMMENT 'ITEM 评物品 / RENTER 评租客',
    target_id    BIGINT      NOT NULL,
    rating       INT         NOT NULL,
    comment      VARCHAR(300) DEFAULT NULL,
    created_at   DATETIME    NOT NULL,
    PRIMARY KEY (id),
    KEY idx_reviews_target (target_type, target_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评价';

CREATE TABLE IF NOT EXISTS user_events (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    user_id    BIGINT      NOT NULL,
    type       VARCHAR(16) NOT NULL,
    item_id    BIGINT      DEFAULT NULL,
    category   VARCHAR(32) DEFAULT NULL,
    keyword    VARCHAR(64) DEFAULT NULL,
    dwell_ms   INT         NOT NULL DEFAULT 0,
    created_at DATETIME    NOT NULL,
    PRIMARY KEY (id),
    KEY idx_events_user (user_id, created_at),
    KEY idx_events_type (type, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS audit_logs (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    actor_id       BIGINT       DEFAULT NULL,
    actor_username VARCHAR(60)  DEFAULT NULL,
    actor_name     VARCHAR(60)  DEFAULT NULL,
    action         VARCHAR(40)  NOT NULL,
    target_type    VARCHAR(30)  DEFAULT NULL,
    target_id      BIGINT       DEFAULT NULL,
    detail         VARCHAR(500) DEFAULT NULL,
    ip             VARCHAR(64)  DEFAULT NULL,
    created_at     DATETIME     NOT NULL,
    PRIMARY KEY (id),
    KEY idx_audit_created (created_at),
    KEY idx_audit_action (action, created_at),
    KEY idx_audit_actor (actor_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户操作审计日志';
