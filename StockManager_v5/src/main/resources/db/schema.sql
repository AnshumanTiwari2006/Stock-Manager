-- =============================================================
-- StockManager - SQLite schema
-- Run automatically by DBConnection when the database file is new.
-- Dates are stored as text 'YYYY-MM-DD HH:MM:SS' (local time).
-- =============================================================

CREATE TABLE users (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    username        TEXT    NOT NULL UNIQUE,
    password_hash   TEXT    NOT NULL,
    email           TEXT    UNIQUE,
    full_name       TEXT,
    phone           TEXT,
    address_line1   TEXT,
    address_line2   TEXT,
    city            TEXT,
    state           TEXT,
    pincode         TEXT,
    role            TEXT    NOT NULL DEFAULT 'client'
                    CHECK (role IN ('admin','seller','client','delivery_partner')),
    is_active       INTEGER NOT NULL DEFAULT 1,
    created_at      TEXT    DEFAULT (datetime('now','localtime')),
    updated_at      TEXT    DEFAULT (datetime('now','localtime'))
);
CREATE INDEX idx_users_role ON users(role);

CREATE TABLE categories (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    name            TEXT    NOT NULL,
    slug            TEXT    NOT NULL UNIQUE,
    description     TEXT,
    parent_id       INTEGER REFERENCES categories(id) ON DELETE SET NULL,
    display_order   INTEGER DEFAULT 0,
    is_active       INTEGER NOT NULL DEFAULT 1
);

CREATE TABLE products (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    name             TEXT    NOT NULL,
    sku              TEXT    UNIQUE,
    description      TEXT,
    price            REAL    NOT NULL CHECK (price > 0),
    discount_percent INTEGER NOT NULL DEFAULT 0 CHECK (discount_percent BETWEEN 0 AND 90),
    stock_quantity   INTEGER NOT NULL DEFAULT 0,
    category_id      INTEGER REFERENCES categories(id) ON DELETE SET NULL,
    seller_id        INTEGER REFERENCES users(id) ON DELETE SET NULL,
    image_url        TEXT,
    weight_grams     INTEGER,
    dimensions       TEXT,
    min_order_qty    INTEGER NOT NULL DEFAULT 1,
    max_order_qty    INTEGER NOT NULL DEFAULT 100,
    is_active        INTEGER NOT NULL DEFAULT 1,
    created_at       TEXT    DEFAULT (datetime('now','localtime')),
    updated_at       TEXT    DEFAULT (datetime('now','localtime'))
);
CREATE INDEX idx_products_category ON products(category_id);
CREATE INDEX idx_products_seller   ON products(seller_id);

CREATE TABLE product_images (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    product_id      INTEGER NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    image_url       TEXT    NOT NULL,
    display_order   INTEGER DEFAULT 0,
    is_primary      INTEGER DEFAULT 0
);

CREATE TABLE warehouses (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    name            TEXT    NOT NULL,
    address         TEXT,
    city            TEXT,
    state           TEXT,
    pincode         TEXT,
    manager_id      INTEGER REFERENCES users(id) ON DELETE SET NULL,
    is_active       INTEGER NOT NULL DEFAULT 1,
    created_at      TEXT    DEFAULT (datetime('now','localtime'))
);

CREATE TABLE warehouse_stock (
    id                INTEGER PRIMARY KEY AUTOINCREMENT,
    warehouse_id      INTEGER NOT NULL REFERENCES warehouses(id) ON DELETE CASCADE,
    product_id        INTEGER NOT NULL REFERENCES products(id)   ON DELETE CASCADE,
    quantity          INTEGER NOT NULL DEFAULT 0,
    reorder_level     INTEGER DEFAULT 10,
    last_restocked_at TEXT,
    UNIQUE (warehouse_id, product_id)
);

CREATE TABLE orders (
    id                  INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id             INTEGER NOT NULL REFERENCES users(id),
    total_amount        REAL    NOT NULL,
    status              TEXT    NOT NULL DEFAULT 'pending'
                        CHECK (status IN ('pending','confirmed','processing','assigned','picked_up',
                                          'in_transit','out_for_delivery','delivered','cancelled','returned')),
    shipping_name       TEXT,
    shipping_phone      TEXT,
    shipping_address    TEXT,
    billing_address     TEXT,
    payment_method      TEXT    DEFAULT 'cod',
    payment_status      TEXT    DEFAULT 'pending' CHECK (payment_status IN ('pending','paid','refunded')),
    delivery_partner_id INTEGER REFERENCES users(id) ON DELETE SET NULL,
    tracking_number     TEXT,
    estimated_delivery  TEXT,
    actual_delivery     TEXT,
    notes               TEXT,
    cancelled_reason    TEXT,
    cancelled_at        TEXT,
    order_date          TEXT    DEFAULT (datetime('now','localtime')),
    updated_at          TEXT    DEFAULT (datetime('now','localtime'))
);
CREATE INDEX idx_orders_user     ON orders(user_id);
CREATE INDEX idx_orders_status   ON orders(status);
CREATE INDEX idx_orders_delivery ON orders(delivery_partner_id);
CREATE INDEX idx_orders_date     ON orders(order_date);

CREATE TABLE order_items (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    order_id         INTEGER NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    product_id       INTEGER NOT NULL REFERENCES products(id),
    quantity         INTEGER NOT NULL,
    unit_price       REAL    NOT NULL,        -- price actually charged (after discount)
    subtotal         REAL    NOT NULL,
    list_price       REAL,                    -- seller price before discount
    discount_percent INTEGER NOT NULL DEFAULT 0,
    packed_at        TEXT                     -- set when the seller packs this line
);
CREATE INDEX idx_items_order ON order_items(order_id);

CREATE TABLE order_status_history (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    order_id        INTEGER NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    old_status      TEXT,
    new_status      TEXT    NOT NULL,
    changed_by      INTEGER REFERENCES users(id) ON DELETE SET NULL,
    changed_at      TEXT    DEFAULT (datetime('now','localtime')),
    remarks         TEXT
);
CREATE INDEX idx_history_order ON order_status_history(order_id);

CREATE TABLE delivery_assignments (
    id                  INTEGER PRIMARY KEY AUTOINCREMENT,
    order_id            INTEGER NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    partner_id          INTEGER NOT NULL REFERENCES users(id),
    assigned_at         TEXT    DEFAULT (datetime('now','localtime')),
    accepted_at         TEXT,
    picked_up_at        TEXT,
    delivered_at        TEXT,
    status              TEXT    NOT NULL DEFAULT 'assigned'
                        CHECK (status IN ('assigned','accepted','picked_up','in_transit','delivered','failed','declined')),
    failure_reason      TEXT,
    delivery_proof_url  TEXT
);
CREATE INDEX idx_da_partner ON delivery_assignments(partner_id);
CREATE INDEX idx_da_order   ON delivery_assignments(order_id);

CREATE TABLE delivery_zones (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    zone_name       TEXT    NOT NULL,
    city            TEXT,
    state           TEXT,
    pincode_prefix  TEXT
);

CREATE TABLE delivery_partner_zones (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    partner_id      INTEGER NOT NULL REFERENCES users(id)          ON DELETE CASCADE,
    zone_id         INTEGER NOT NULL REFERENCES delivery_zones(id) ON DELETE CASCADE,
    UNIQUE (partner_id, zone_id)
);

CREATE TABLE returns (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    order_id        INTEGER NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    order_item_id   INTEGER REFERENCES order_items(id) ON DELETE SET NULL,
    reason          TEXT,
    status          TEXT    NOT NULL DEFAULT 'requested'
                    CHECK (status IN ('requested','approved','rejected','picked_up','refunded')),
    requested_at    TEXT    DEFAULT (datetime('now','localtime')),
    resolved_at     TEXT,
    resolved_by     INTEGER REFERENCES users(id) ON DELETE SET NULL
);

CREATE TABLE notifications (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id         INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title           TEXT    NOT NULL,
    message         TEXT,
    type            TEXT    DEFAULT 'info',
    is_read         INTEGER NOT NULL DEFAULT 0,
    link            TEXT,
    created_at      TEXT    DEFAULT (datetime('now','localtime'))
);
CREATE INDEX idx_notif_user ON notifications(user_id, is_read);

CREATE TABLE audit_log (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id         INTEGER REFERENCES users(id) ON DELETE SET NULL,
    action          TEXT    NOT NULL,
    entity_type     TEXT,
    entity_id       INTEGER,
    details         TEXT,
    ip_address      TEXT,
    created_at      TEXT    DEFAULT (datetime('now','localtime'))
);
CREATE INDEX idx_audit_date ON audit_log(created_at);

CREATE TABLE app_settings (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    setting_key     TEXT    NOT NULL UNIQUE,
    setting_value   TEXT,
    updated_at      TEXT    DEFAULT (datetime('now','localtime'))
);
