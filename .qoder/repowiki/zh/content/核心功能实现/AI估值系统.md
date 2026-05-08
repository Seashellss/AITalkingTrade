# AI估值系统

<cite>
**本文引用的文件**
- [ValuationController.java](file://backend/src/main/java/com/aidata/controller/ValuationController.java)
- [ValuationService.java](file://backend/src/main/java/com/aidata/service/ValuationService.java)
- [ValuationServiceImpl.java](file://backend/src/main/java/com/aidata/service/impl/ValuationServiceImpl.java)
- [AiValuationUtil.java](file://backend/src/main/java/com/aidata/util/AiValuationUtil.java)
- [ValuationConfirmDTO.java](file://backend/src/main/java/com/aidata/dto/ValuationConfirmDTO.java)
- [ValuationResult.java](file://backend/src/main/java/com/aidata/entity/ValuationResult.java)
- [ValuationResultVO.java](file://backend/src/main/java/com/aidata/vo/ValuationResultVO.java)
- [ValuationResultMapper.java](file://backend/src/main/java/com/aidata/mapper/ValuationResultMapper.java)
- [Conversation.java](file://backend/src/main/java/com/aidata/entity/Conversation.java)
- [ConversationStatus.java](file://backend/src/main/java/com/aidata/enums/ConversationStatus.java)
- [ValuationStatus.java](file://backend/src/main/java/com/aidata/enums/ValuationStatus.java)
- [ResultVO.java](file://backend/src/main/java/com/aidata/vo/ResultVO.java)
- [application.yml](file://backend/src/main/resources/application.yml)
- [valuation.js](file://miniprogram/pages/valuation/valuation.js)
- [init.sql](file://sql/init.sql)
</cite>

## 目录
1. [简介](#简介)
2. [项目结构](#项目结构)
3. [核心组件](#核心组件)
4. [架构总览](#架构总览)
5. [详细组件分析](#详细组件分析)
6. [依赖分析](#依赖分析)
7. [性能考虑](#性能考虑)
8. [故障排查指南](#故障排查指南)
9. [结论](#结论)
10. [附录](#附录)

## 简介
本系统为“AI对话数据交易平台”的AI估值模块，提供基于大模型的多维度评分与价格估算能力，并通过人工确认完成最终定价。系统包含以下关键能力：
- 多维度评分：信息密度、逻辑连贯性、领域专业度、创新性、完整性
- 价格计算：由AI输出的综合得分与预估价格，支持Mock模式与真实API两种执行路径
- 估值确认：用户对AI估值结果进行接受或拒绝，触发对话状态流转与数据脱敏
- 状态管理：对话与估值状态枚举及流转控制
- 前后端接口：AI估值创建、结果查询、确认接口，以及小程序前端调用示例

## 项目结构
后端采用Spring Boot分层架构，主要目录与职责如下：
- controller：对外HTTP接口入口，负责接收请求、鉴权上下文注入、返回统一结果包装
- service：业务逻辑层，包含服务接口与实现类
- util：工具类，封装AI估值调用、Mock模式、响应解析等
- dto/vo：数据传输对象与视图对象
- entity/mapper：实体与MyBatis映射
- enums：状态枚举
- resources：配置文件与Mapper XML

```mermaid
graph TB
subgraph "后端"
C["控制器<br/>ValuationController"]
S["服务层<br/>ValuationServiceImpl"]
U["工具类<br/>AiValuationUtil"]
M1["实体<br/>ValuationResult"]
M2["实体<br/>Conversation"]
E1["枚举<br/>ValuationStatus"]
E2["枚举<br/>ConversationStatus"]
D1["DTO<br/>ValuationConfirmDTO"]
V1["VO<br/>ValuationResultVO"]
V2["VO<br/>ResultVO"]
R["资源<br/>application.yml"]
end
subgraph "前端小程序"
JS["页面脚本<br/>valuation.js"]
end
JS --> C
C --> S
S --> U
S --> M1
S --> M2
S --> E1
S --> E2
C --> V1
C --> V2
U --> R
```

图表来源
- [ValuationController.java:1-36](file://backend/src/main/java/com/aidata/controller/ValuationController.java#L1-L36)
- [ValuationServiceImpl.java:1-114](file://backend/src/main/java/com/aidata/service/impl/ValuationServiceImpl.java#L1-L114)
- [AiValuationUtil.java:1-147](file://backend/src/main/java/com/aidata/util/AiValuationUtil.java#L1-L147)
- [ValuationResult.java:1-31](file://backend/src/main/java/com/aidata/entity/ValuationResult.java#L1-L31)
- [Conversation.java:1-30](file://backend/src/main/java/com/aidata/entity/Conversation.java#L1-L30)
- [ValuationStatus.java:1-24](file://backend/src/main/java/com/aidata/enums/ValuationStatus.java#L1-L24)
- [ConversationStatus.java:1-26](file://backend/src/main/java/com/aidata/enums/ConversationStatus.java#L1-L26)
- [ValuationConfirmDTO.java:1-10](file://backend/src/main/java/com/aidata/dto/ValuationConfirmDTO.java#L1-L10)
- [ValuationResultVO.java:1-24](file://backend/src/main/java/com/aidata/vo/ValuationResultVO.java#L1-L24)
- [ResultVO.java:1-38](file://backend/src/main/java/com/aidata/vo/ResultVO.java#L1-L38)
- [application.yml:1-42](file://backend/src/main/resources/application.yml#L1-L42)
- [valuation.js:1-78](file://miniprogram/pages/valuation/valuation.js#L1-L78)

章节来源
- [ValuationController.java:1-36](file://backend/src/main/java/com/aidata/controller/ValuationController.java#L1-L36)
- [ValuationServiceImpl.java:1-114](file://backend/src/main/java/com/aidata/service/impl/ValuationServiceImpl.java#L1-L114)
- [AiValuationUtil.java:1-147](file://backend/src/main/java/com/aidata/util/AiValuationUtil.java#L1-L147)
- [application.yml:1-42](file://backend/src/main/resources/application.yml#L1-L42)

## 核心组件
- 控制器层：提供AI估值创建、结果查询、确认三个REST接口，统一返回ResultVO包装
- 服务层：实现估值创建、结果查询、确认逻辑；处理状态变更与数据持久化
- 工具层：封装AI调用（Mock或真实），构建Prompt，解析响应，异常处理
- 数据层：实体与Mapper映射数据库表，VO用于接口返回
- 枚举层：定义对话与估值状态，保证状态一致性

章节来源
- [ValuationController.java:18-34](file://backend/src/main/java/com/aidata/controller/ValuationController.java#L18-L34)
- [ValuationService.java:6-12](file://backend/src/main/java/com/aidata/service/ValuationService.java#L6-L12)
- [ValuationServiceImpl.java:34-92](file://backend/src/main/java/com/aidata/service/impl/ValuationServiceImpl.java#L34-L92)
- [AiValuationUtil.java:38-105](file://backend/src/main/java/com/aidata/util/AiValuationUtil.java#L38-L105)
- [ValuationResult.java:14-29](file://backend/src/main/java/com/aidata/entity/ValuationResult.java#L14-L29)
- [ValuationResultVO.java:9-23](file://backend/src/main/java/com/aidata/vo/ValuationResultVO.java#L9-L23)
- [ValuationStatus.java:3-6](file://backend/src/main/java/com/aidata/enums/ValuationStatus.java#L3-L6)
- [ConversationStatus.java:3-8](file://backend/src/main/java/com/aidata/enums/ConversationStatus.java#L3-L8)

## 架构总览
系统采用前后端分离，小程序通过HTTP接口调用后端，后端通过服务层协调工具类与数据访问层完成业务闭环。

```mermaid
sequenceDiagram
participant MP as "小程序"
participant Ctrl as "ValuationController"
participant Svc as "ValuationServiceImpl"
participant Util as "AiValuationUtil"
participant DB as "数据库"
MP->>Ctrl : POST /api/valuation/create/{conversationId}
Ctrl->>Svc : createValuation(userId, conversationId)
Svc->>DB : 查询对话并校验归属
Svc->>Util : evaluate(originalContent)
alt Mock模式开启
Util-->>Svc : 返回Mock评分与价格
else 真实API
Util->>Util : 构建Prompt并调用外部API
Util-->>Svc : 解析AI响应为评分与价格
end
Svc->>DB : 写入估值结果并更新对话状态
Svc-->>Ctrl : 返回ValuationResultVO
Ctrl-->>MP : ResultVO.success(data)
MP->>Ctrl : POST /api/valuation/confirm
Ctrl->>Svc : confirmValuation(userId, dto)
Svc->>DB : 更新估值状态与对话状态
Svc-->>Ctrl : void
Ctrl-->>MP : ResultVO.success()
MP->>Ctrl : GET /api/valuation/{conversationId}
Ctrl->>Svc : getValuationResult(conversationId)
Svc->>DB : 查询估值结果
Svc-->>Ctrl : ValuationResultVO
Ctrl-->>MP : ResultVO.success(data)
```

图表来源
- [ValuationController.java:18-34](file://backend/src/main/java/com/aidata/controller/ValuationController.java#L18-L34)
- [ValuationServiceImpl.java:34-92](file://backend/src/main/java/com/aidata/service/impl/ValuationServiceImpl.java#L34-L92)
- [AiValuationUtil.java:38-105](file://backend/src/main/java/com/aidata/util/AiValuationUtil.java#L38-L105)
- [ValuationResultMapper.java:12-13](file://backend/src/main/java/com/aidata/mapper/ValuationResultMapper.java#L12-L13)

## 详细组件分析

### AI估值工具类AiValuationUtil
- Prompt工程设计
  - 角色设定：专业对话数据质量评估专家
  - 指标要求：严格JSON格式返回五个维度评分与预估价格
  - 输入限制：对输入内容长度做截断，避免超长上下文
- API调用封装
  - 使用OkHttp发送POST请求至外部模型API
  - 设置Authorization与Content-Type头部
  - 超时配置：连接30秒，读取60秒
- 响应解析
  - 支持去除Markdown代码块标记的AI输出
  - 提取指定字段并设置默认值，确保健壮性
- 错误处理
  - 对非成功响应抛出运行时异常
  - IO异常捕获并包装为运行时异常
- Mock模式
  - 开关来自配置项app.mock-mode
  - 随机生成各维度分数与总分，计算预估价格，保证最小价格阈值

```mermaid
flowchart TD
Start(["进入evaluate"]) --> CheckMock{"是否启用Mock模式?"}
CheckMock --> |是| MockEval["mockEvaluate"]
CheckMock --> |否| RealEval["realEvaluate"]
MockEval --> BuildMock["随机生成维度分数<br/>计算总分与价格"]
RealEval --> BuildPrompt["buildPrompt构造提示词"]
BuildPrompt --> SendReq["OkHttp发送请求"]
SendReq --> ParseResp["parseAiResult解析JSON"]
BuildMock --> ReturnMock["返回Mock结果"]
ParseResp --> ReturnReal["返回真实结果"]
```

图表来源
- [AiValuationUtil.java:38-105](file://backend/src/main/java/com/aidata/util/AiValuationUtil.java#L38-L105)
- [application.yml:4-5](file://backend/src/main/resources/application.yml#L4-L5)

章节来源
- [AiValuationUtil.java:19-29](file://backend/src/main/java/com/aidata/util/AiValuationUtil.java#L19-L29)
- [AiValuationUtil.java:38-65](file://backend/src/main/java/com/aidata/util/AiValuationUtil.java#L38-L65)
- [AiValuationUtil.java:67-105](file://backend/src/main/java/com/aidata/util/AiValuationUtil.java#L67-L105)
- [AiValuationUtil.java:107-119](file://backend/src/main/java/com/aidata/util/AiValuationUtil.java#L107-L119)
- [AiValuationUtil.java:121-145](file://backend/src/main/java/com/aidata/util/AiValuationUtil.java#L121-L145)
- [application.yml:4-5](file://backend/src/main/resources/application.yml#L4-L5)

### 估值确认流程与参数验证
- 参数验证
  - ValuationConfirmDTO包含conversationId与accepted布尔值
  - 服务层在确认前校验估值记录是否存在且归属当前用户
- 人工审核机制
  - 接受：估值状态置为ACCEPTED，对话状态置为ON_SALE，同时标记为已脱敏
  - 拒绝：估值状态置为REJECTED
- 最终价格确定
  - 价格来源于AI评分结果；Mock模式下价格为随机计算后的最小阈值

```mermaid
flowchart TD
Enter(["进入confirmValuation"]) --> LoadRes["按conversationId加载估值记录"]
LoadRes --> CheckOwner{"记录存在且归属当前用户?"}
CheckOwner --> |否| ThrowErr["抛出异常"]
CheckOwner --> |是| Judge{"accepted为true?"}
Judge --> |是| Accept["状态=ACCEPTED<br/>对话状态=ON_SALE<br/>isDesensitized=1"]
Judge --> |否| Reject["状态=REJECTED"]
Accept --> Save["更新记录并提交事务"]
Reject --> Save
Save --> Done(["结束"])
```

图表来源
- [ValuationServiceImpl.java:74-92](file://backend/src/main/java/com/aidata/service/impl/ValuationServiceImpl.java#L74-L92)
- [ValuationConfirmDTO.java:6-8](file://backend/src/main/java/com/aidata/dto/ValuationConfirmDTO.java#L6-L8)
- [ConversationStatus.java:4-8](file://backend/src/main/java/com/aidata/enums/ConversationStatus.java#L4-L8)
- [ValuationStatus.java:4-6](file://backend/src/main/java/com/aidata/enums/ValuationStatus.java#L4-L6)

章节来源
- [ValuationConfirmDTO.java:1-10](file://backend/src/main/java/com/aidata/dto/ValuationConfirmDTO.java#L1-L10)
- [ValuationServiceImpl.java:74-92](file://backend/src/main/java/com/aidata/service/impl/ValuationServiceImpl.java#L74-L92)

### 估值状态管理
- 估值状态枚举
  - PENDING：待确认
  - ACCEPTED：用户接受
  - REJECTED：用户拒绝
- 对话状态枚举
  - PENDING_VALUATION：待估值
  - VALUATED：已估值
  - ON_SALE：已上架
  - SOLD：已售出
  - OFF_SALE：已下架
- 状态流转
  - 创建估值：对话状态从PENDING_VALUATION变为VALUATED
  - 确认接受：对话状态从VALUATED变为ON_SALE，并标记脱敏
  - 确认拒绝：仅估值状态变为REJECTED

```mermaid
stateDiagram-v2
[*] --> 待估值
待估值 --> 已估值 : "创建估值"
已估值 --> 待确认 : "AI评分完成"
待确认 --> 用户接受 : "用户接受"
待确认 --> 用户拒绝 : "用户拒绝"
用户接受 --> 已上架 : "标记脱敏并上架"
用户拒绝 --> [*]
已上架 --> 已售出 : "交易完成"
已售出 --> 已下架 : "下架"
```

图表来源
- [ConversationStatus.java:3-8](file://backend/src/main/java/com/aidata/enums/ConversationStatus.java#L3-L8)
- [ValuationStatus.java:3-6](file://backend/src/main/java/com/aidata/enums/ValuationStatus.java#L3-L6)
- [ValuationServiceImpl.java:59-90](file://backend/src/main/java/com/aidata/service/impl/ValuationServiceImpl.java#L59-L90)

章节来源
- [ConversationStatus.java:1-26](file://backend/src/main/java/com/aidata/enums/ConversationStatus.java#L1-L26)
- [ValuationStatus.java:1-24](file://backend/src/main/java/com/aidata/enums/ValuationStatus.java#L1-L24)
- [ValuationServiceImpl.java:34-62](file://backend/src/main/java/com/aidata/service/impl/ValuationServiceImpl.java#L34-L62)
- [ValuationServiceImpl.java:74-92](file://backend/src/main/java/com/aidata/service/impl/ValuationServiceImpl.java#L74-L92)

### 数据模型与存储
- 估值结果表字段
  - 包含五维评分、总分、预估价格、状态、创建时间等
  - 一对一关联对话ID
- 对话表字段
  - 记录上传来源、原始内容、脱敏内容、状态、是否脱敏等
- 初始化SQL
  - 创建数据库与四张核心表，包含索引与注释

```mermaid
erDiagram
USER {
bigint id PK
varchar openid UK
varchar unionid
varchar nickname
varchar avatar_url
varchar phone
decimal wallet_balance
decimal total_income
int total_uploads
int total_sales
tinyint status
datetime created_at
datetime updated_at
tinyint deleted
}
CONVERSATION {
bigint id PK
bigint user_id FK
varchar title
varchar ai_platform
tinyint upload_type
text original_content
text desensitized_content
tinyint status
tinyint is_desensitized
datetime created_at
datetime updated_at
tinyint deleted
}
CONVERSATION_ROUND {
bigint id PK
bigint conversation_id FK
int round_no
varchar role
text content
datetime created_at
}
VALUATION_RESULT {
bigint id PK
bigint conversation_id UK
bigint user_id FK
int info_density_score
int logic_score
int professional_score
int innovation_score
int completeness_score
int total_score
decimal estimated_price
text valuation_detail
tinyint status
datetime created_at
datetime updated_at
}
USER ||--o{ CONVERSATION : "拥有"
CONVERSATION ||--o{ CONVERSATION_ROUND : "包含"
CONVERSATION ||--|| VALUATION_RESULT : "产生"
```

图表来源
- [init.sql:4-71](file://sql/init.sql#L4-L71)
- [Conversation.java:14-28](file://backend/src/main/java/com/aidata/entity/Conversation.java#L14-L28)
- [ValuationResult.java:15-29](file://backend/src/main/java/com/aidata/entity/ValuationResult.java#L15-L29)

章节来源
- [init.sql:1-71](file://sql/init.sql#L1-L71)
- [Conversation.java:1-30](file://backend/src/main/java/com/aidata/entity/Conversation.java#L1-L30)
- [ValuationResult.java:1-31](file://backend/src/main/java/com/aidata/entity/ValuationResult.java#L1-L31)

### API接口文档

- AI估值创建
  - 方法与路径：POST /api/valuation/create/{conversationId}
  - 请求头：Authorization等鉴权头（由拦截器注入userId）
  - 路径参数：
    - conversationId：对话ID（Long）
  - 成功响应：ResultVO.success(data)，data为ValuationResultVO
  - 异常：若对话不存在或不属于当前用户，抛出运行时异常
  - 示例：小程序调用见valuation.js的createValuation

- 估值结果查询
  - 方法与路径：GET /api/valuation/{conversationId}
  - 路径参数：
    - conversationId：对话ID（Long）
  - 成功响应：ResultVO.success(data)，data为ValuationResultVO或null
  - 场景：用户可在确认前查看AI评分与预估价格

- 估值确认
  - 方法与路径：POST /api/valuation/confirm
  - 请求体：ValuationConfirmDTO
    - conversationId：对话ID（Long）
    - accepted：是否接受（Boolean）
  - 成功响应：ResultVO.success()
  - 行为：
    - accepted=true：估值状态置为ACCEPTED，对话状态置为ON_SALE，标记脱敏
    - accepted=false：估值状态置为REJECTED

章节来源
- [ValuationController.java:18-34](file://backend/src/main/java/com/aidata/controller/ValuationController.java#L18-L34)
- [ValuationService.java:8-12](file://backend/src/main/java/com/aidata/service/ValuationService.java#L8-L12)
- [ValuationConfirmDTO.java:6-8](file://backend/src/main/java/com/aidata/dto/ValuationConfirmDTO.java#L6-L8)
- [valuation.js:17-27](file://miniprogram/pages/valuation/valuation.js#L17-L27)
- [valuation.js:44-76](file://miniprogram/pages/valuation/valuation.js#L44-L76)

## 依赖分析
- 组件耦合
  - 控制器依赖服务接口；服务实现依赖工具类、Mapper与枚举
  - 工具类依赖OkHttp与FastJSON，受配置驱动
- 外部依赖
  - MySQL数据库（MyBatis-Plus）
  - 外部AI模型API（DeepSeek）
- 关键依赖链
  - 小程序 → 控制器 → 服务 → 工具 → 外部API/数据库
  - 服务 → Mapper → 实体

```mermaid
graph LR
MP["小程序"] --> CTRL["ValuationController"]
CTRL --> SVC["ValuationServiceImpl"]
SVC --> UTIL["AiValuationUtil"]
SVC --> MAPPER["ValuationResultMapper"]
SVC --> ENUM1["ValuationStatus"]
SVC --> ENUM2["ConversationStatus"]
UTIL --> CONF["application.yml"]
MAPPER --> DB["MySQL"]
```

图表来源
- [ValuationController.java:1-36](file://backend/src/main/java/com/aidata/controller/ValuationController.java#L1-L36)
- [ValuationServiceImpl.java:1-114](file://backend/src/main/java/com/aidata/service/impl/ValuationServiceImpl.java#L1-L114)
- [AiValuationUtil.java:1-147](file://backend/src/main/java/com/aidata/util/AiValuationUtil.java#L1-L147)
- [ValuationResultMapper.java:1-15](file://backend/src/main/java/com/aidata/mapper/ValuationResultMapper.java#L1-L15)
- [application.yml:38-42](file://backend/src/main/resources/application.yml#L38-L42)

章节来源
- [ValuationServiceImpl.java:25-32](file://backend/src/main/java/com/aidata/service/impl/ValuationServiceImpl.java#L25-L32)
- [AiValuationUtil.java:19-29](file://backend/src/main/java/com/aidata/util/AiValuationUtil.java#L19-L29)
- [ValuationResultMapper.java:12-13](file://backend/src/main/java/com/aidata/mapper/ValuationResultMapper.java#L12-L13)

## 性能考虑
- Mock模式
  - 在开发与测试阶段启用，避免外部API调用延迟与成本
  - 配置项app.mock-mode默认开启，便于快速迭代
- API调用优化
  - OkHttp连接与读取超时合理设置，防止阻塞
  - Prompt长度限制，避免过长上下文导致响应缓慢
- 数据库优化
  - 估值结果表按conversation_id建立唯一索引，查询高效
  - 对user_id与状态字段建立索引，提升统计与筛选效率

章节来源
- [application.yml:4-5](file://backend/src/main/resources/application.yml#L4-L5)
- [AiValuationUtil.java:31-34](file://backend/src/main/java/com/aidata/util/AiValuationUtil.java#L31-L34)
- [AiValuationUtil.java:107-118](file://backend/src/main/java/com/aidata/util/AiValuationUtil.java#L107-L118)
- [init.sql:65-70](file://sql/init.sql#L65-L70)

## 故障排查指南
- AI估值接口请求失败
  - 现象：抛出运行时异常，包含HTTP状态码
  - 排查：检查api-key、api-url、网络连通性
  - 参考：realEvaluate中的异常抛出位置
- AI估值请求异常
  - 现象：IO异常被捕获并包装为运行时异常
  - 排查：关注网络波动、超时、代理设置
- 估值记录不存在或归属不符
  - 现象：确认接口抛出异常
  - 排查：确认传入的conversationId与当前用户匹配
- Mock模式未生效
  - 现象：仍调用真实API
  - 排查：检查app.mock-mode配置值与环境变量

章节来源
- [AiValuationUtil.java:91-104](file://backend/src/main/java/com/aidata/util/AiValuationUtil.java#L91-L104)
- [ValuationServiceImpl.java:77-80](file://backend/src/main/java/com/aidata/service/impl/ValuationServiceImpl.java#L77-L80)
- [application.yml:4-5](file://backend/src/main/resources/application.yml#L4-L5)

## 结论
本系统通过清晰的分层架构与状态机设计，实现了从AI多维度评分到人工确认再到状态流转的完整闭环。AI估值工具类提供了灵活的Mock与真实API切换机制，服务层承担了严谨的参数校验与业务规则，前端小程序则提供了直观的操作体验。建议在生产环境中关闭Mock模式，完善监控与告警，持续优化Prompt与评分稳定性。

## 附录

### 前端调用示例（小程序）
- 创建估值：调用POST /api/valuation/create/{conversationId}
- 确认出售：调用POST /api/valuation/confirm，传入{conversationId, accepted:true}
- 拒绝出售：调用POST /api/valuation/confirm，传入{conversationId, accepted:false}
- 查询结果：调用GET /api/valuation/{conversationId}

章节来源
- [valuation.js:17-27](file://miniprogram/pages/valuation/valuation.js#L17-L27)
- [valuation.js:44-76](file://miniprogram/pages/valuation/valuation.js#L44-L76)