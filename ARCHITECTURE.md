# WealthWave 架构设计

## 1. 总体架构

系统采用前后端分离设计：

- 前端：Vue 3 + Vite，负责组合总览、持仓列表、交易记录与下单交互
- 后端：Spring Boot 3.5.13 + MyBatis，提供 REST API
- 数据库：MySQL，负责持久化组合、资产、持仓、订单、交易与快照
- 外部行情：优先读取缓存行情 API，失败后回退到本地配置价格

```mermaid
flowchart LR
    A["Vue 3 Frontend"] --> B["Spring Boot REST API"]
    B --> C["Portfolio Service"]
    B --> D["Transaction Service"]
    B --> E["Order Service"]
    C --> F["MyBatis Mapper"]
    D --> F
    E --> F
    D --> G["Market Data Service"]
    E --> G
    F --> H["MySQL"]
    G --> I["Yahoo Cached Quote API / Fallback Prices"]
```

## 2. 分层说明

### 前端层

- `views/`
  - `DashboardView.vue`：总览页，展示总资产、分布、走势、快捷交易
  - `HoldingsView.vue`：持仓表格页
  - `TransactionsView.vue`：交易流水和订单页
- `components/`
  - `AppShell.vue`：侧边栏与顶部导航
  - `TradePanel.vue`：买入、卖出、创建订单
  - `PerformanceChart.vue`：组合柱状图
  - `AllocationDonut.vue`：资产分布环图

### 后端层

- `controller`：统一 REST 出口
- `service`：组合估值、交易结算、订单处理、行情集成
- `mapper`：MyBatis 持久层
- `domain`：数据库实体对象
- `dto`：请求/响应对象

## 3. 关键数据模型

基于原始 `docs` 做了两点增强：

- 新增 `asset` 表
  - 让 `ticker`、名称、资产类型脱离交易和持仓表，避免重复字段
- 新增 `portfolio_snapshot` 表
  - 用于保存每日组合价值快照，为前端绩效走势提供稳定数据来源

核心表：

- `portfolio`
- `asset`
- `holding`
- `trade_record`
- `orders`
- `portfolio_snapshot`

## 4. 核心业务流程

### 买入流程

1. 前端提交买入请求
2. 后端校验组合和现金余额
3. 若资产不存在则自动建立 `asset`
4. 写入或更新 `holding`
5. 扣减 `portfolio.cash`
6. 写入 `trade_record`
7. 前端刷新组合详情与持仓

### 卖出流程

1. 前端提交卖出请求
2. 后端校验持仓数量
3. 根据持仓均价计算已实现收益
4. 更新或删除 `holding`
5. 增加 `portfolio.cash`
6. 写入 `trade_record`

### 订单流程

1. 创建订单时落 `orders`
2. 若为 `MARKET` 单，则调用 `MarketDataService`
3. 立即转入买入/卖出逻辑执行
4. 订单状态直接记为 `FILLED`
5. `LIMIT` 单保持 `PENDING`

## 5. 前端视觉策略

页面风格参考 `stitch3` 中的 “The Sovereign Gallery”：

- 深海军蓝 + 浅雾蓝表面层次
- 大字号标题与留白
- 少边框、多背景层
- 仪表盘、表格和卡片统一圆角与玻璃感顶部导航

## 6. 技术约束与说明

- 按需求不做登录与权限
- 接口统一采用 REST 风格
- 价格数据存在外部网络依赖，因此实现了 fallback 价格，保证本地演示可用
- Java 代码按 `17` 编译，满足 Spring Boot 3.x 兼容要求；本地可使用 JDK 26 运行
