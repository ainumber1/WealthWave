投资组合管理项目

[目录]

## 概述

目标：设计一个用于管理金融投资组合的应用程序。

投资组合可能包含部分或全部的股票、债券、现金 等资产。

## 技术目标

### 前端核心需求：
前端应该能够帮助用户（按优先级排序）：
- 浏览投资组合
- 投资组合的表现（最好以图形化方式展示）
- 组合中添加项目
- 组合中移除项目

### 后端核心需求：
1. 根据前端的需求实现 API，要求遵循 REST 风格

### 注意事项：
1. 不需要身份验证，假设只有单一用户，即无需管理用户
2. 持久化存储使用Mysql
3. 提供 REST API 文档

### 项目环境
后端环境：Springboot3.5.13+Mybatis+Mysql
前端环境：可自行选择框架

附录 D：金融数据来源

可以从 Yahoo 获取金融数据
Java API
	•	https://github.com/sstrickx/yahoofinance-api

提供了一个示例 API 可获取模拟金融数据：
	•	地址：https://c4rm9elh30.execute-api.us-east-1.amazonaws.com/default/cachedPriceData?ticker=TSLA
	•	功能：后台缓存 Yahoo 数据，避免过多请求
	•	默认支持的股票代码（Tickers）：C、AMZN、TSLA、FB、AAPL
