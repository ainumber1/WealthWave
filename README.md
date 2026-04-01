# WealthWave 投资组合管理系统

## 项目结构

```text
wealthwave/
├── backend/   # Spring Boot 3.5.13 + MyBatis + MySQL
├── frontend/  # Vue 3 + Vite
├── README.md
├── ARCHITECTURE.md
└── API_DOC.md
```

## 快速启动

### 1. 初始化数据库

执行 [schema.sql](/Users/vigor/Desktop/wealthwave/backend/src/main/resources/db/schema.sql)：

```sql
source /Users/vigor/Desktop/wealthwave/backend/src/main/resources/db/schema.sql;
```

默认会创建 `wealthwave` 数据库，并写入一个示例组合 `portfolio_id=1`。

如果你沿用我这次启动时创建的临时 MySQL 实例，默认连接参数是：

- `DB_HOST=localhost`
- `DB_PORT=3307`
- `DB_NAME=wealthwave`
- `DB_USERNAME=root`
- `DB_PASSWORD=` 空密码

### 2. 启动后端

编辑 [application.yml](/Users/vigor/Desktop/wealthwave/backend/src/main/resources/application.yml) 中的 MySQL 用户名和密码，然后运行：

```bash
cd /Users/vigor/Desktop/wealthwave/backend
mvn spring-boot:run
```

说明：
- Spring Boot 版本按需求固定为 `3.5.13`
- 编译目标为 `Java 17`
- 运行环境可使用本地 `JDK 26`，但字节码兼容级别保持在 `17`

### 3. 启动前端

```bash
cd /Users/vigor/Desktop/wealthwave/frontend
npm install
npm run dev
```

前端默认地址：
- [http://localhost:5173](http://localhost:5173)

后端默认地址：
- [http://localhost:8080](http://localhost:8080)

## 已实现功能

- 投资组合列表与详情查询
- 买入与卖出股票
- 创建市价单与限价单
- 持仓明细、盈亏、资产分布、7 日绩效展示
- 交易流水与订单记录查询
- 持仓分页、Ticker/类型筛选、删除持仓
- 订单分页、Ticker/状态筛选、取消待成交订单
- 行情查询接口，支持外部接口与本地兜底价格
- 全局操作提示弹窗，风格与主界面统一
- 快速交易可从任意 tab 跳转回 Dashboard 交易区
- 新增 `Market` 页面，展示可交易资产池与最新行情
- 快速买卖使用固定数量、固定手续费、当前行情价；挂单模块可自定义数量与单价

## 参考文档

- [架构设计](/Users/vigor/Desktop/wealthwave/ARCHITECTURE.md)
- [接口文档](/Users/vigor/Desktop/wealthwave/API_DOC.md)
- [数据库脚本](/Users/vigor/Desktop/wealthwave/backend/src/main/resources/db/schema.sql)
