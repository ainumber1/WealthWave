# 数据库表

- 投资组合
```sql
# 可以理解为账号
CREATE TABLE portfolio (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL comment '组合名称',
    description VARCHAR(255),
    cash DECIMAL(18,4) NOT NULL DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);
```

- 持仓表
```sql
CREATE TABLE holding (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    portfolio_id BIGINT NOT NULL,
    asset_id BIGINT NOT NULL,
    quantity DECIMAL(18,4) NOT NULL,
    avg_price DECIMAL(18,4) NOT NULL,
    cost DECIMAL(18,4) NOT NULL ,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    UNIQUE KEY uk_portfolio_asset (portfolio_id, asset_id)
);
```

- 交易表
```sql
CREATE TABLE trade_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    portfolio_id BIGINT NOT NULL,
    asset_id BIGINT NOT NULL,
    
    type ENUM('BUY','SELL') NOT NULL,
    quantity DECIMAL(18,4) NOT NULL,
    price DECIMAL(18,4) NOT NULL,
    fee DECIMAL(18,4) DEFAULT 0,
    
    trade_time DATETIME NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);
```

- 订单表
```sql
# 未来可添加部分成交的字段
CREATE TABLE orders (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    portfolio_id BIGINT NOT NULL,
    asset_id BIGINT NOT NULL,
    
    type ENUM('MARKET','LIMIT') NOT NULL,
    side ENUM('BUY','SELL') NOT NULL,
    
    quantity DECIMAL(18,4) NOT NULL,
    price DECIMAL(18,4),
    
    status ENUM('PENDING','FILLED','CANCELLED') DEFAULT 'PENDING',
    trigger_type ENUM('NONE','STOP_LOSS','TAKE_PROFIT') DEFAULT 'NONE',
    trigger_price DECIMAL(18,4),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);
```

- 当前的行情需要通过模拟金融数据（包括股票、债券等）实时接入
  
提供了一个示例 API 可获取模拟金融数据：
- 地址：https://c4rm9elh30.execute-api.us-east-1.amazonaws.com/default/cachedPriceData?ticker=TSLA
- 功能：可后台缓存 Yahoo 数据，避免过多请求
- 默认支持的股票代码（Tickers）：C、AMZN、TSLA、FB、AAPL

# workflow
- 场景一：买入股票

POST /api/transactions/buy
```json
{
  "portfolioId": 1,
  "ticker": "AAPL",
  "quantity": 10,
  "price": 150,
  "fee": 1.5
}
{
  "success": true,
  "message": "Buy order executed",
  "data": {
    "holding": {
      "ticker": "AAPL",
      "quantity": 20,
      "avgPrice": 145,
      "cost": 2900
    }
  }
}
```
```text
流程：
前端请求
↓
OrderController
↓
OrderService
↓
MarketDataService（调用 API）
↓
获取 TSLA 当前价格
↓
生成订单（成交）
↓
写 trade_record
↓
更新 holding
↓
返回结果
```

```text
如果 holding 不存在：
新建
quantity = 本次数量
avg_price = 本次价格
如果存在：
new_cost = old + buy + fee
new_quantity = old_quantity + quantity
new_avg_price = new_cost / new_quantity
```

- 场景二：卖出股票

POST /api/transactions/sell
```json
{
  "portfolioId": 1,
  "ticker": "AAPL",
  "quantity": 5,
  "price": 160,
  "fee": 1.5
}
{
  "success": true,
  "message": "Sell order executed",
  "data": {
    "holding": {
      "ticker": "AAPL",
      "quantity": 15,
      "avgPrice": 145
    },
    "profit": 75
  }
}
{
  "success": false,
  "message": "Insufficient holdings"
}
```
```text
profit = (sell_price - avg_price) * quantity - fee
```

- 场景三：查询投资组合

GET /api/portfolios/{id}
```json
// 响应
{
  "success": true,
  "message": "portfolio detail",
  "data": {
    "id": 1,
    "name": "长期投资",
    "totalValue": 25000,
    "cost": 22000,
    "profit": 3000,
    "holdings": [
      {
        "ticker": "AAPL",
        "quantity": 10,
        "avgPrice": 150,
        "currentPrice": 170,
        "marketValue": 1700,
        "profit": 200
      }
    ]
  }
}
```
```text
流程：
前端请求
↓
PortfolioController
↓
PortfolioService
↓
查询 holding
↓
循环每个 ticker 调用 MarketDataService
↓
计算收益
↓
返回前端
```

- 场景四：查询交易记录

GET /api/transactions?portfolioId=1

```json
{
  "success": true,
  "message": "transaction records",
  "data": [
    {
      "type": "BUY",
      "ticker": "AAPL",
      "quantity": 10,
      "price": 150,
      "tradeTime": "2026-03-30T10:00:00"
    },
    {
      "type": "SELL",
      "ticker": "AAPL",
      "quantity": 5,
      "price": 160
    }
  ]
}
```

- 场景五：创建订单

POST /api/orders
```json
{
  "portfolioId": 1,
  "ticker": "AAPL",
  "type": "LIMIT",  // 如果是market，状态立即FILLED
  "side": "BUY",
  "quantity": 10,
  "price": 150
}
{
  "success": true,
  "message": "Order created",
  "data": {
    "orderId": 1001,
    "status": "PENDING"
  }
}
```
```text
用户点击买入
↓
如果是 MARKET
    → 调 API 获取价格
    → 成交
如果是 LIMIT
    → 存 orders（FILLED时成交）
```

- 场景六：取消挂单

DELETE /api/orders/{id}
```json
{
  "success": true,
  "message": "Order cancelled",
}
```

- 场景七：查询挂单

GET /api/orders?portfolioId=1
```json
{
  "success": true,
  "message": "Your Orders",
  "data": [
    {
      "id": 1001,
      "ticker": "AAPL",
      "status": "PENDING"
    }
  ]
}
```

- 场景八：组合收益

GET /api/portfolios/{id}/performance
```json
{
  "success": true,
  "data": [
    { "date": "2026-03-01", "value": 20000 }
  ],
  "message": "profit"
}
```

- 场景九：查看当前市场

功能：实时查看当前可买卖的投资产品（可分类查看、分行业查看等）