# WealthWave REST API 文档

## 通用响应格式

```json
{
  "success": true,
  "message": "portfolio detail",
  "data": {}
}
```

## 1. 创建投资组合

`POST /api/portfolios`

请求：

```json
{
  "name": "Global Growth",
  "description": "Long-term diversified allocation",
  "cash": 50000
}
```

## 2. 查询投资组合列表

`GET /api/portfolios`

返回字段包含：

- `cash`
- `holdingsValue`
- `totalValue`
- `cost`
- `profit`
- `profitRate`
- `holdings`
- `performance`
- `allocations`

## 3. 查询投资组合详情

`GET /api/portfolios/{id}`

示例：

```json
{
  "success": true,
  "message": "portfolio detail",
  "data": {
    "id": 1,
    "name": "Global Growth",
    "cash": 47392.2,
    "holdingsValue": 2150.0,
    "totalValue": 49542.2,
    "cost": 50010.0,
    "profit": -467.8,
    "profitRate": -0.0094,
    "holdings": [
      {
        "ticker": "AAPL",
        "assetName": "Apple Inc.",
        "assetType": "STOCK",
        "quantity": 10,
        "avgPrice": 180.1,
        "currentPrice": 188.52,
        "marketValue": 1885.2,
        "profit": 84.2,
        "profitRate": 0.0467
      }
    ],
    "performance": [
      { "label": "03-25", "value": 47000.0 },
      { "label": "03-31", "value": 49542.2 }
    ],
    "allocations": [
      { "assetType": "STOCK", "value": 1885.2, "ratio": 0.8768 }
    ]
  }
}
```

## 4. 买入资产

`POST /api/transactions/buy`

```json
{
  "portfolioId": 1,
  "ticker": "AAPL",
  "quantity": 10,
  "price": 180,
  "fee": 1
}
```

成功响应：

```json
{
  "success": true,
  "message": "Buy order executed",
  "data": {
    "holding": {
      "ticker": "AAPL",
      "quantity": 10,
      "avgPrice": 180.1,
      "cost": 1801
    },
    "cash": 48199,
    "profit": 0
  }
}
```

失败场景：

- 组合不存在
- 现金不足

## 5. 卖出资产

`POST /api/transactions/sell`

```json
{
  "portfolioId": 1,
  "ticker": "AAPL",
  "quantity": 5,
  "price": 190,
  "fee": 1
}
```

失败场景：

- 资产不存在
- 持仓不足

## 6. 查询交易记录

`GET /api/transactions?portfolioId=1`

支持参数：

- `page`
- `pageSize`
- `type`
- `ticker`

返回：

```json
{
  "records": [
    {
      "id": 1,
      "type": "BUY",
      "ticker": "AAPL",
      "assetName": "Apple Inc.",
      "quantity": 10,
      "price": 180,
      "amount": 1801,
      "fee": 1,
      "realizedProfit": 0,
      "tradeTime": "2026-03-31T14:20:00"
    }
  ],
  "total": 1,
  "page": 1,
  "pageSize": 10
}
```

## 7. 创建订单

`POST /api/orders`

```json
{
  "portfolioId": 1,
  "ticker": "AAPL",
  "type": "LIMIT",
  "side": "BUY",
  "quantity": 10,
  "price": 175,
  "triggerType": "NONE"
}
```

说明：

- `MARKET` 单会即时成交并写入交易记录
- `LIMIT` 单仅创建订单，状态默认为 `PENDING`
- 可同时传入 `stopLossPrice` 与 `takeProfitPrice`
- 对于即时成交的买入单，系统会自动生成对应的保护单

## 8. 查询订单列表

`GET /api/orders?portfolioId=1`

支持参数：

- `page`
- `pageSize`
- `status`
- `side`
- `ticker`

## 9. 取消订单

`PATCH /api/orders/{orderId}/cancel`

说明：

- 仅允许取消 `PENDING` 状态订单

## 10. 创建保护单

`POST /api/orders/protection`

请求：

```json
{
  "portfolioId": 1,
  "ticker": "AAPL",
  "quantity": 1,
  "stopLossPrice": 175,
  "takeProfitPrice": 195
}
```

说明：

- 会按输入价格生成 `STOP_LOSS` 和 `TAKE_PROFIT` 两张待执行保护单
- 当前实现默认生成 `SELL` 方向保护单，适用于买入后的仓位保护

## 11. 分页查询持仓

`GET /api/portfolios/{id}/holdings`

支持参数：

- `page`
- `pageSize`
- `assetType`
- `ticker`

## 12. 删除持仓

`DELETE /api/portfolios/{portfolioId}/holdings/{ticker}`

说明：

- 当前实现为按最新行情执行一次“市价清仓”
- 会同步更新现金与交易记录

## 13. 查询行情

`GET /api/market/quote?ticker=AAPL`

返回：

```json
{
  "success": true,
  "message": "market quote",
  "data": {
    "ticker": "AAPL",
    "price": 188.52,
    "changePercent": 0.02,
    "asOf": "2026-03-31T14:30:00",
    "fallback": true
  }
}
```

## 14. 查询可交易资产池

`GET /api/market/assets`

当前内置支持资产：

- `AAPL`
- `AMZN`
- `TSLA`
- `FB`
- `C`

说明：

- 数据源参考用户提供的缓存行情地址：
  [cachedPriceData?ticker=TSLA](https://c4rm9elh30.execute-api.us-east-1.amazonaws.com/default/cachedPriceData?ticker=TSLA)
- 可通过替换 `ticker` 参数获取对应行情
