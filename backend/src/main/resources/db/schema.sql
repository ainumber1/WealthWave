CREATE DATABASE IF NOT EXISTS wealthwave DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE wealthwave;

CREATE TABLE IF NOT EXISTS asset (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    ticker VARCHAR(32) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    asset_type VARCHAR(30) NOT NULL DEFAULT 'STOCK',
    market VARCHAR(50),
    currency VARCHAR(10) NOT NULL DEFAULT 'USD',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS portfolio (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(255),
    cash DECIMAL(18,4) NOT NULL DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS holding (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    portfolio_id BIGINT NOT NULL,
    asset_id BIGINT NOT NULL,
    quantity DECIMAL(18,4) NOT NULL,
    avg_price DECIMAL(18,4) NOT NULL,
    cost DECIMAL(18,4) NOT NULL,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_portfolio_asset (portfolio_id, asset_id)
);

CREATE TABLE IF NOT EXISTS trade_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    portfolio_id BIGINT NOT NULL,
    asset_id BIGINT NOT NULL,
    type ENUM('BUY', 'SELL') NOT NULL,
    quantity DECIMAL(18,4) NOT NULL,
    price DECIMAL(18,4) NOT NULL,
    fee DECIMAL(18,4) DEFAULT 0,
    amount DECIMAL(18,4) NOT NULL,
    realized_profit DECIMAL(18,4) DEFAULT 0,
    trade_time DATETIME NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS orders (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    portfolio_id BIGINT NOT NULL,
    asset_id BIGINT NOT NULL,
    type ENUM('MARKET', 'LIMIT') NOT NULL,
    side ENUM('BUY', 'SELL') NOT NULL,
    quantity DECIMAL(18,4) NOT NULL,
    price DECIMAL(18,4),
    status ENUM('PENDING', 'FILLED', 'CANCELLED') NOT NULL DEFAULT 'PENDING',
    trigger_type ENUM('NONE', 'STOP_LOSS', 'TAKE_PROFIT') NOT NULL DEFAULT 'NONE',
    trigger_price DECIMAL(18,4),
    stop_loss_price DECIMAL(18,4),
    take_profit_price DECIMAL(18,4),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

ALTER TABLE orders
    ADD COLUMN IF NOT EXISTS stop_loss_price DECIMAL(18,4) NULL,
    ADD COLUMN IF NOT EXISTS take_profit_price DECIMAL(18,4) NULL;

CREATE TABLE IF NOT EXISTS portfolio_snapshot (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    portfolio_id BIGINT NOT NULL,
    snapshot_date DATE NOT NULL,
    total_value DECIMAL(18,4) NOT NULL,
    total_cost DECIMAL(18,4) NOT NULL,
    cash DECIMAL(18,4) NOT NULL,
    UNIQUE KEY uk_snapshot_portfolio_date (portfolio_id, snapshot_date)
);

INSERT INTO asset (ticker, name, asset_type, market, currency)
VALUES
    ('AAPL', 'Apple Inc.', 'STOCK', 'NASDAQ', 'USD'),
    ('AMZN', 'Amazon.com, Inc.', 'STOCK', 'NASDAQ', 'USD'),
    ('TSLA', 'Tesla, Inc.', 'STOCK', 'NASDAQ', 'USD'),
    ('FB', 'Meta Platforms, Inc. (Legacy FB)', 'STOCK', 'NASDAQ', 'USD'),
    ('META', 'Meta Platforms, Inc.', 'STOCK', 'NASDAQ', 'USD'),
    ('C', 'Citigroup Inc.', 'STOCK', 'NYSE', 'USD'),
    ('BND', 'Vanguard Total Bond Market ETF', 'BOND', 'NASDAQ', 'USD')
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    asset_type = VALUES(asset_type),
    market = VALUES(market),
    currency = VALUES(currency);

INSERT INTO portfolio (id, name, description, cash)
VALUES (1, 'Global Growth', 'Long-term diversified allocation', 50000.0000)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    description = VALUES(description),
    cash = VALUES(cash);
