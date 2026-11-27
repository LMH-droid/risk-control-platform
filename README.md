# 采购与付款风控系统（Procurement & Payment Risk Control）

面向商贸企业的采购付款环节风险识别系统。把「合同 → 采购订单 → 入库 → 发票 → 付款」
这条业务链路上的异常模式，抽象成**可配置的规则引擎 + 多算法融合评分**，
对每笔订单输出风险分、风险等级和可解释的触发原因。

项目使用 **H2 内存数据库 + 内置建表与演示数据**，克隆后无需安装任何外部依赖即可启动。

---

## 一、技术栈

| 层 | 技术 |
|---|---|
| 运行时 | JDK 21 |
| 框架 | Spring Boot 3.5.0 |
| 持久层 | MyBatis-Plus 3.5.9 |
| 数据库 | H2（内存模式，兼容 MySQL 语法） |
| 规则引擎 | Aviator 5.4.3 表达式引擎 |
| 实时推送 | Spring WebFlux + SSE |
| API 文档 | SpringDoc OpenAPI 2.7.0 (Swagger UI) |
| 工具 | Lombok |

## 二、业务模型

系统的领域建模围绕「一笔采购付款是否可信」这个问题展开，
涉及 9 张核心表：

```
department（部门）
    │
employee（员工）───┐
                    │
supplier（供应商）───┼──→ purchase_order（采购订单）
    │               │           │
    │               │           ├──→ receiving_note（入库单）
    │               │           ├──→ invoice（发票）
    │               │           └──→ payment（付款）
    │               │
    └──→ contract（合同）

                risk_result（风险结果）
                     ↑
        每笔订单经规则引擎 + 模型引擎评估后写入
```

关键设计：**风险结果独立成表**（`risk_result`），与订单解耦。
这样一笔订单可以被多次评估（数据变化后重算），保留历史评分轨迹，
也方便做风险趋势统计。

## 三、风险识别架构

分两层并行评估，再融合：

```
                    ┌────────────────────────┐
                    │  订单上下文（Context）   │
                    │  金额/供应商/入库/发票/  │
                    │  付款记录/价格偏离度...  │
                    └───────────┬────────────┘
                                │
              ┌─────────────────┴─────────────────┐
              │                                   │
      ┌───────▼────────┐                 ┌────────▼────────┐
      │   规则引擎层    │                 │   模型引擎层     │
      │  Aviator 表达式 │                 │  多算法融合      │
      │  4 条内置规则   │                 │  启发式加权      │
      └───────┬────────┘                 └────────┬────────┘
              │                                   │
              └─────────────────┬─────────────────┘
                                │
                    ┌───────────▼────────────┐
                    │  加权融合 → 0~100 风险分 │
                    │  映射风险等级 + 风险标签  │
                    └────────────────────────┘
```

### 内置规则（`RiskRuleService`）

| 规则 ID | 名称 | 检测逻辑 | 权重 |
|---|---|---|---|
| R001 | 重复付款检测 | 同一张发票对应多笔付款 | 30 |
| R002 | 价格偏离检测 | 采购单价偏离同类别历史均值 | 25 |
| R003 | 虚假采购检测 | 订单无入库记录，或供应商信用不可信 | 25 |
| R004 | 频率异常检测 | 短时间同一供应商高频交易 | 20 |

每条规则输出 `confidence`（置信度 0~1），最终得分为
`Σ confidence × weight / 100`，再归一化到 0~100。

### 模型引擎（`RiskModelService`）

Demo 版用**启发式加权**模拟模型推理，把订单摘要特征（供应商信用等级、
是否有入库记录、价格偏离度、付款次数）折算成分数并给出自然语言原因。
生产环境可替换为 JPMML-Evaluator 加载真实 PMML 模型，接口不需要改。

## 四、接口

| 方法 | 路径 | 说明 |
|---|---|---|
| `GET` | `/api/dashboard` | 风控看板汇总（待评估数、风险分布、趋势） |
| `GET` | `/api/efficiency` | 效率指标（评估耗时、自动化率等） |
| `GET` | `/api/orders` | 采购订单列表（分页） |
| `GET` | `/api/orders/{id}` | 订单详情（含关联的入库/发票/付款） |
| `POST` | `/api/orders/{id}/evaluate` | 对单笔订单执行风控评估 |
| `POST` | `/api/orders/evaluate-all` | 批量评估全部订单 |
| `GET` | `/api/risk/rules` | 查询当前启用的规则列表与权重 |
| `GET` | `/api/suppliers` | 供应商列表 |
| `GET` | `/api/suppliers/risk-stats` | 供应商风险统计 |
| `GET` | `/api/stream/alerts` | SSE 实时风险预警流 |

启动后可直接访问 `http://localhost:8080/swagger-ui.html` 调试全部接口。

## 五、目录结构

```
risk-control-platform/
├── pom.xml
└── src/main/
    ├── java/com/rcp/
    │   ├── RiskControlApplication.java
    │   ├── config/
    │   │   ├── MybatisPlusConfig.java
    │   │   └── WebConfig.java            # CORS 配置
    │   ├── controller/                   # 6 个 REST 控制器
    │   ├── dto/                          # ApiResponse / DashboardDTO / ...
    │   ├── entity/                       # 9 个领域实体
    │   ├── mapper/                       # MyBatis-Plus Mapper
    │   └── service/
    │       ├── rule/RiskRuleService.java      # 规则引擎
    │       ├── model/RiskModelService.java    # 模型引擎
    │       ├── stream/StreamService.java      # SSE 实时预警
    │       ├── OrderService.java
    │       ├── DashboardService.java
    │       └── EfficiencyService.java
    └── resources/
        ├── application.yml
        └── db/
            ├── schema.sql                # 建表语句
            └── data.sql                  # 演示数据（含注入的风险模式）
```

## 六、快速开始

### 启动

```bash
mvn clean package -DskipTests
java -jar target/risk-control-backend-1.0.0.jar
```

或者直接在 IDE 里运行 `RiskControlApplication`。

启动时 Spring 会自动执行 `schema.sql` 建表、`data.sql` 灌入演示数据，
**不需要手工建库**。

### 试一下

```bash
# 1. 看规则列表
curl http://localhost:8080/api/risk/rules

# 2. 看订单列表
curl http://localhost:8080/api/orders

# 3. 评估单笔订单
curl -X POST http://localhost:8080/api/orders/1/evaluate

# 4. 批量评估
curl -X POST http://localhost:8080/api/orders/evaluate-all

# 5. 看板汇总
curl http://localhost:8080/api/dashboard

# 6. 实时预警流（Ctrl+C 退出）
curl -N http://localhost:8080/api/stream/alerts
```

### 换成 MySQL

把 `application.yml` 的 datasource 换成 MySQL 配置即可，
`schema.sql` 使用标准语法，`MODE=MySQL` 下已在 H2 验证过。

## 七、设计取舍

**1. 为什么规则用 Aviator 而不是硬编码 if-else**

风控规则的变化频率远高于业务代码。硬编码的规则每次调整都要改代码、发版；
用表达式引擎可以把规则描述抽到配置层，业务方能自己维护。
代价是表达式有性能开销，所以这里只对候选集做表达式求值，
而不是对全表逐条计算。

**2. 为什么规则分和模型分要分别保留**

规则分的价值是**可解释**（「因为同一发票付了两次款」），
模型分的价值是**覆盖未知模式**。只给一个融合总分，业务人员不信任；
只给规则，抓不到规则没写到的异常。所以 `risk_result` 表里
`rule_detail` 和 `model_detail` 分别存储，前端可以分层展示。

**3. 为什么用 H2 而不是让使用者自己装 MySQL**

这是一个可复现性的取舍。让每个想跑起来的人先装数据库、导数据，
会直接劝退大部分阅读者。H2 内存模式 + 内置 SQL 让「克隆 → 启动 → 看到数据」
控制在两条命令内。生产环境换 MySQL 只需要改一行配置。

## 八、已知局限

- 模型层是启发式模拟，不是真实的 XGBoost 模型（接口已预留，可替换 PMML）；
- `data.sql` 是脚本生成的模拟数据，风险模式是人为注入的，不代表真实分布；
- SSE 预警流用固定随机种子生成，用于演示推送链路，不是真实事件流；
- 没有接入认证授权，所有接口匿名可访问，仅为演示环境设计；
- 规则不支持热更新，修改需要改代码重启。

## 九、License

MIT
