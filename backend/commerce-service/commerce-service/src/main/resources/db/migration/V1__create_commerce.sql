-- Store settings: one row per app (currency, tax, flat shipping).
CREATE TABLE commerce_settings (
    id                  BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id           NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    app_id              BIGINT         NOT NULL,
    currency            NVARCHAR(3)    DEFAULT 'INR' NOT NULL,
    tax_percent         DECIMAL(5,2)   DEFAULT 0 NOT NULL,
    shipping_fee        DECIMAL(19,2)  DEFAULT 0 NOT NULL,
    free_shipping_over  DECIMAL(19,2)  NULL,
    updated_by          NVARCHAR(64)   NULL,
    updated_at          DATETIME2      NULL,
    row_version         BIGINT         DEFAULT 0 NOT NULL,
    CONSTRAINT uk_commerce_settings_app UNIQUE (app_id)
);

CREATE TABLE commerce_categories (
    id              BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id       NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    app_id          BIGINT         NOT NULL,
    name            NVARCHAR(150)  NOT NULL,
    slug            NVARCHAR(150)  NOT NULL,
    parent_id       BIGINT         NULL,
    created_by      NVARCHAR(64)   NULL,
    created_at      DATETIME2      NOT NULL,
    updated_by      NVARCHAR(64)   NULL,
    updated_at      DATETIME2      NULL,
    row_version     BIGINT         DEFAULT 0 NOT NULL,
    CONSTRAINT uk_commerce_categories_app_slug UNIQUE (app_id, slug)
);

CREATE TABLE commerce_products (
    id                BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id         NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    app_id            BIGINT         NOT NULL,
    name              NVARCHAR(200)  NOT NULL,
    slug              NVARCHAR(200)  NOT NULL,
    description       NVARCHAR(MAX)  NULL,
    images            NVARCHAR(MAX)  NULL,
    price             DECIMAL(19,2)  NOT NULL,
    compare_at_price  DECIMAL(19,2)  NULL,
    currency          NVARCHAR(3)    DEFAULT 'INR' NOT NULL,
    sku               NVARCHAR(100)  NULL,
    track_inventory   BIT            DEFAULT 0 NOT NULL,
    stock             INT            DEFAULT 0 NOT NULL,
    status            NVARCHAR(20)   DEFAULT 'DRAFT' NOT NULL,
    options           NVARCHAR(MAX)  NULL,
    created_by        NVARCHAR(64)   NULL,
    created_at        DATETIME2      NOT NULL,
    updated_by        NVARCHAR(64)   NULL,
    updated_at        DATETIME2      NULL,
    row_version       BIGINT         DEFAULT 0 NOT NULL,
    CONSTRAINT uk_commerce_products_app_slug UNIQUE (app_id, slug)
);
CREATE INDEX ix_commerce_products_app_status ON commerce_products (app_id, status);

CREATE TABLE commerce_product_categories (
    product_id      BIGINT NOT NULL,
    category_id     BIGINT NOT NULL,
    CONSTRAINT pk_commerce_product_categories PRIMARY KEY (product_id, category_id),
    CONSTRAINT fk_commerce_pc_product FOREIGN KEY (product_id) REFERENCES commerce_products (id) ON DELETE CASCADE
);
CREATE INDEX ix_commerce_pc_category ON commerce_product_categories (category_id);

CREATE TABLE commerce_product_variants (
    id              BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    product_id      BIGINT         NOT NULL,
    sku             NVARCHAR(100)  NULL,
    option_values   NVARCHAR(MAX)  NULL,
    price           DECIMAL(19,2)  NULL,
    stock           INT            DEFAULT 0 NOT NULL,
    row_version     BIGINT         DEFAULT 0 NOT NULL,
    CONSTRAINT fk_commerce_variants_product FOREIGN KEY (product_id) REFERENCES commerce_products (id) ON DELETE CASCADE
);
CREATE INDEX ix_commerce_variants_product ON commerce_product_variants (product_id);

CREATE TABLE commerce_coupons (
    id              BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id       NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    app_id          BIGINT         NOT NULL,
    code            NVARCHAR(50)   NOT NULL,
    coupon_type     NVARCHAR(10)   NOT NULL,
    coupon_value    DECIMAL(19,2)  NOT NULL,
    min_order       DECIMAL(19,2)  NULL,
    starts_at       DATETIME2      NULL,
    ends_at         DATETIME2      NULL,
    usage_limit     INT            NULL,
    used_count      INT            DEFAULT 0 NOT NULL,
    active          BIT            DEFAULT 1 NOT NULL,
    created_by      NVARCHAR(64)   NULL,
    created_at      DATETIME2      NOT NULL,
    updated_by      NVARCHAR(64)   NULL,
    updated_at      DATETIME2      NULL,
    row_version     BIGINT         DEFAULT 0 NOT NULL,
    CONSTRAINT uk_commerce_coupons_app_code UNIQUE (app_id, code)
);

-- Carts of (anonymous) visitors; only the SHA-256 of the cart token is stored.
CREATE TABLE commerce_carts (
    id              BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id       NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    app_id          BIGINT         NOT NULL,
    token_hash      NVARCHAR(64)   NOT NULL,
    status          NVARCHAR(20)   DEFAULT 'OPEN' NOT NULL,
    coupon_code     NVARCHAR(50)   NULL,
    created_at      DATETIME2      NOT NULL,
    updated_at      DATETIME2      NULL,
    row_version     BIGINT         DEFAULT 0 NOT NULL
);
CREATE INDEX ix_commerce_carts_app ON commerce_carts (app_id);

CREATE TABLE commerce_cart_items (
    id              BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    cart_id         BIGINT  NOT NULL,
    product_id      BIGINT  NOT NULL,
    variant_id      BIGINT  NULL,
    quantity        INT     NOT NULL,
    CONSTRAINT fk_commerce_cart_items_cart FOREIGN KEY (cart_id) REFERENCES commerce_carts (id) ON DELETE CASCADE
);
CREATE INDEX ix_commerce_cart_items_cart ON commerce_cart_items (cart_id);

CREATE TABLE commerce_orders (
    id                  BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    tenant_id           NVARCHAR(64)   DEFAULT 'default' NOT NULL,
    app_id              BIGINT         NOT NULL,
    order_number        NVARCHAR(40)   NOT NULL,
    status              NVARCHAR(20)   NOT NULL,
    member_id           BIGINT         NULL,
    cart_id             BIGINT         NULL,
    customer_name       NVARCHAR(150)  NOT NULL,
    customer_email      NVARCHAR(254)  NOT NULL,
    customer_phone      NVARCHAR(40)   NULL,
    ship_line1          NVARCHAR(200)  NOT NULL,
    ship_line2          NVARCHAR(200)  NULL,
    ship_city           NVARCHAR(100)  NOT NULL,
    ship_state          NVARCHAR(100)  NULL,
    ship_postal_code    NVARCHAR(20)   NOT NULL,
    ship_country        NVARCHAR(100)  NOT NULL,
    currency            NVARCHAR(3)    NOT NULL,
    subtotal            DECIMAL(19,2)  NOT NULL,
    discount            DECIMAL(19,2)  NOT NULL,
    tax                 DECIMAL(19,2)  NOT NULL,
    shipping            DECIMAL(19,2)  NOT NULL,
    total               DECIMAL(19,2)  NOT NULL,
    coupon_code         NVARCHAR(50)   NULL,
    payment_method      NVARCHAR(20)   NOT NULL,
    payment_reference   NVARCHAR(100)  NULL,
    paid_at             DATETIME2      NULL,
    created_at          DATETIME2      NOT NULL,
    updated_by          NVARCHAR(64)   NULL,
    updated_at          DATETIME2      NULL,
    row_version         BIGINT         DEFAULT 0 NOT NULL,
    CONSTRAINT uk_commerce_orders_app_number UNIQUE (app_id, order_number)
);
CREATE INDEX ix_commerce_orders_app_status ON commerce_orders (app_id, status);
CREATE INDEX ix_commerce_orders_member ON commerce_orders (app_id, member_id);

-- Order lines are a snapshot (name, sku, price) taken at checkout.
CREATE TABLE commerce_order_items (
    id              BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    order_id        BIGINT         NOT NULL,
    product_id      BIGINT         NOT NULL,
    variant_id      BIGINT         NULL,
    product_name    NVARCHAR(200)  NOT NULL,
    sku             NVARCHAR(100)  NULL,
    image_url       NVARCHAR(2000) NULL,
    option_values   NVARCHAR(MAX)  NULL,
    unit_price      DECIMAL(19,2)  NOT NULL,
    quantity        INT            NOT NULL,
    line_total      DECIMAL(19,2)  NOT NULL,
    CONSTRAINT fk_commerce_order_items_order FOREIGN KEY (order_id) REFERENCES commerce_orders (id) ON DELETE CASCADE
);
CREATE INDEX ix_commerce_order_items_order ON commerce_order_items (order_id);

-- Every order status change (including creation) for the order timeline.
CREATE TABLE commerce_order_history (
    id              BIGINT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    order_id        BIGINT         NOT NULL,
    status          NVARCHAR(20)   NOT NULL,
    changed_at      DATETIME2      NOT NULL,
    note            NVARCHAR(500)  NULL,
    CONSTRAINT fk_commerce_order_history_order FOREIGN KEY (order_id) REFERENCES commerce_orders (id) ON DELETE CASCADE
);
CREATE INDEX ix_commerce_order_history_order ON commerce_order_history (order_id);
