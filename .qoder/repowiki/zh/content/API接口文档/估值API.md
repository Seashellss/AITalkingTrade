# 估值API

<cite>
**本文档引用的文件**
- [ValuationController.java](file://backend/src/main/java/com/aidata/controller/ValuationController.java)
- [ValuationService.java](file://backend/src/main/java/com/aidata/service/ValuationService.java)
- [ValuationServiceImpl.java](file://backend/src/main/java/com/aidata/service/impl/ValuationServiceImpl.java)
- [ValuationConfirmDTO.java](file://backend/src/main/java/com/aidata/dto/ValuationConfirmDTO.java)
- [ValuationResultVO.java](file://backend/src/main/java/com/aidata/vo/ValuationResultVO.java)
- [AiValuationUtil.java](file://backend/src/main/java/com/aidata/util/AiValuationUtil.java)
- [ValuationResult.java](file://backend/src/main/java/com/aidata/entity/ValuationResult.java)
- [ValuationResultMapper.java](file://backend/src/main/java/com/aidata/mapper/ValuationResultMapper.java)
- [ValuationStatus.java](file://backend/src/main/java/com/aidata/enums/ValuationStatus.java)
- [ConversationStatus.java](file://backend/src/main/java/com/aidata/enums/ConversationStatus.java)
- [Conversation.java](file://backend/src/main/java/com/aidata/entity/Conversation.java)
- [application.yml](file://backend/src/main/resources/application.yml)
- [ResultVO.java](file://backend/src/main/java/com/aidata/vo/ResultVO.java)
</cite>

## 目录
1. [简介](#简介)
2. [项目结构](#项目结构)
3. [核心组件](#核心组件)
4. [架构概览](#架构概览)
5. [详细组件分析](#详细组件分析)
6. [依赖关系分析](#依赖关系分析)
7. [性能考虑](#性能考虑)
8. [故障排除指南](#故障排除指南)
9. [结论](#结论)
10. [附录](#附录)

## 简介

本文件为AI对话数据交易平台的估值API接口详细文档。系统提供了完整的AI对话数据质量评估功能，包括自动AI估值、人工确认、状态管理和结果查询等核心能力。本文档详细说明了所有估值相关接口的调用方式、参数结构、返回格式以及完整的业务流程。

## 项目结构

估值系统采用标准的Spring Boot三层架构设计，主要包含以下模块：

```mermaid
graph TB
subgraph "控制器层"
VC[ValuationController]
end
subgraph "服务层"
VS[ValuationService]
VSI[ValuationServiceImpl]
end
subgraph "工具层"
AVU[AiValuationUtil]
end
subgraph "数据访问层"
VRM[ValuationResultMapper]
CM[ConversationMapper]
end
subgraph "实体层"
VR[ValuationResult]
C[Conversation]
end
subgraph "配置层"
APP[application.yml]
end
VC --> VS
VS --> VSI
VSI --> AVU
VSI --> VRM
VSI --> CM
VRM --> VR
CM --> C
AVU --> APP
```

**图表来源**
- [ValuationController.java:1-36](file://backend/src/main/java/com/aidata/controller/ValuationController.java#L1-L36)
- [ValuationServiceImpl.java:1-114](file://backend/src/main/java/com/aidata/service/impl/ValuationServiceImpl.java#L1-L114)
- [AiValuationUtil.java:1-147](file://backend/src/main/java/com/aidata/util/AiValuationUtil.java#L1-L147)

**章节来源**
- [ValuationController.java:1-36](file://backend/src/main/java/com/aidata/controller/ValuationController.java#L1-L36)
- [ValuationService.java:1-14](file://backend/src/main/java/com/aidata/service/ValuationService.java#L1-L14)

## 核心组件

### 接口定义

系统提供三个核心估值接口：

1. **AI估值创建接口**: `POST /api/valuation/create/{conversationId}`
2. **估值结果查询接口**: `GET /api/valuation/{conversationId}`
3. **估值确认接口**: `POST /api/valuation/confirm`

### 数据传输对象

#### ValuationConfirmDTO 参数结构
- `conversationId`: 对话记录ID（Long类型）
- `accepted`: 用户确认结果（Boolean类型）

#### ValuationResultVO 返回结构
- `id`: 估值记录ID
- `conversationId`: 关联的对话ID
- `infoDensityScore`: 信息密度评分（0-100）
- `logicScore`: 逻辑连贯性评分（0-100）
- `professionalScore`: 专业度评分（0-100）
- `innovationScore`: 创新性评分（0-100）
- `completenessScore`: 完整性评分（0-100）
- `totalScore`: 综合评分（0-100）
- `estimatedPrice`: 价格估算（元）
- `evaluationSummary`: 评估摘要
- `status`: 状态码
- `statusDesc`: 状态描述
- `createdAt`: 创建时间

**章节来源**
- [ValuationConfirmDTO.java:1-10](file://backend/src/main/java/com/aidata/dto/ValuationConfirmDTO.java#L1-L10)
- [ValuationResultVO.java:1-24](file://backend/src/main/java/com/aidata/vo/ValuationResultVO.java#L1-L24)

## 架构概览

估值系统采用分层架构设计，实现了业务逻辑与数据访问的分离：

```mermaid
sequenceDiagram
participant Client as 客户端
participant Controller as ValuationController
participant Service as ValuationServiceImpl
participant AI as AiValuationUtil
participant DB as 数据库
Client->>Controller : POST /api/valuation/create/{conversationId}
Controller->>Service : createValuation(userId, conversationId)
Service->>DB : 查询对话记录
Service->>AI : evaluate(content)
AI->>AI : Mock模式检查
AI->>AI : 调用AI模型评估
AI-->>Service : 评分结果
Service->>DB : 插入估值记录
Service->>DB : 更新对话状态
Service-->>Controller : ValuationResultVO
Controller-->>Client : ResultVO.success()
```

**图表来源**
- [ValuationController.java:18-22](file://backend/src/main/java/com/aidata/controller/ValuationController.java#L18-L22)
- [ValuationServiceImpl.java:34-63](file://backend/src/main/java/com/aidata/service/impl/ValuationServiceImpl.java#L34-L63)
- [AiValuationUtil.java:38-43](file://backend/src/main/java/com/aidata/util/AiValuationUtil.java#L38-L43)

## 详细组件分析

### AI估值接口实现

#### 触发条件
- 用户必须是对话的所有者
- 对话状态必须为"待估值"
- 对话内容必须存在且有效

#### AI模型选择
系统支持通过配置文件选择不同的AI模型：
- 默认模型: `deepseek-chat`
- 可配置的API端点: `https://api.deepseek.com/chat/completions`
- 认证方式: Bearer Token

#### 评分维度
AI评估包含五个核心维度，每个维度给出0-100的整数评分：

```mermaid
classDiagram
class 评分维度 {
+infoDensityScore : 信息密度
+logicScore : 逻辑连贯性
+professionalScore : 专业度
+innovationScore : 创新性
+completenessScore : 完整性
+totalScore : 综合评分
+estimatedPrice : 价格估算
+evaluationSummary : 评估摘要
}
class AI评估流程 {
+构建提示词
+调用AI模型
+解析JSON响应
+生成评分结果
}
评分维度 --> AI评估流程 : 使用
```

**图表来源**
- [AiValuationUtil.java:107-119](file://backend/src/main/java/com/aidata/util/AiValuationUtil.java#L107-L119)
- [AiValuationUtil.java:121-145](file://backend/src/main/java/com/aidata/util/AiValuationUtil.java#L121-L145)

#### Mock模式使用
系统提供Mock模式用于开发和测试：
- 配置开关: `app.mock-mode: true`
- 随机评分范围: 40-90分
- 价格估算基于总分计算: `estimatedPrice = round(total * 0.15)`
- 最低价格保证: 至少1.0元

**章节来源**
- [AiValuationUtil.java:28-29](file://backend/src/main/java/com/aidata/util/AiValuationUtil.java#L28-L29)
- [AiValuationUtil.java:45-65](file://backend/src/main/java/com/aidata/util/AiValuationUtil.java#L45-L65)

### 估值确认接口实现

#### 确认流程
```mermaid
flowchart TD
Start([开始确认]) --> Validate["验证估值记录"]
Validate --> Valid{"记录存在?"}
Valid --> |否| Error["抛出异常"]
Valid --> |是| CheckAccept{"用户接受?"}
CheckAccept --> |是| Accept["更新状态为已接受"]
CheckAccept --> |否| Reject["更新状态为已拒绝"]
Accept --> UpdateConversation["更新对话状态为上架"]
Reject --> SaveResult["保存确认结果"]
UpdateConversation --> Complete["完成确认"]
SaveResult --> Complete
Error --> End([结束])
Complete --> End
```

**图表来源**
- [ValuationServiceImpl.java:74-92](file://backend/src/main/java/com/aidata/service/impl/ValuationServiceImpl.java#L74-L92)

#### 状态转换
- **用户接受**: 估值状态=已接受，对话状态=已上架
- **用户拒绝**: 估值状态=已拒绝，对话状态保持原状

**章节来源**
- [ValuationServiceImpl.java:76-91](file://backend/src/main/java/com/aidata/service/impl/ValuationServiceImpl.java#L76-L91)
- [ValuationStatus.java:1-24](file://backend/src/main/java/com/aidata/enums/ValuationStatus.java#L1-L24)

### 估值查询接口实现

#### 查询逻辑
- 支持按对话ID查询估值结果
- 返回完整的估值详情和状态信息
- 自动转换状态码为可读描述

**章节来源**
- [ValuationController.java:24-27](file://backend/src/main/java/com/aidata/controller/ValuationController.java#L24-L27)
- [ValuationServiceImpl.java:65-72](file://backend/src/main/java/com/aidata/service/impl/ValuationServiceImpl.java#L65-L72)

## 依赖关系分析

```mermaid
graph LR
subgraph "外部依赖"
HTTP[OkHttp客户端]
JSON[FastJSON]
MySQL[MySQL驱动]
end
subgraph "内部组件"
VC[ValuationController]
VSI[ValuationServiceImpl]
AVU[AiValuationUtil]
VRM[ValuationResultMapper]
CM[ConversationMapper]
end
VC --> VSI
VSI --> AVU
VSI --> VRM
VSI --> CM
AVU --> HTTP
AVU --> JSON
VRM --> MySQL
CM --> MySQL
```

**图表来源**
- [AiValuationUtil.java:31-36](file://backend/src/main/java/com/aidata/util/AiValuationUtil.java#L31-L36)
- [ValuationResultMapper.java:1-15](file://backend/src/main/java/com/aidata/mapper/ValuationResultMapper.java#L1-L15)

### 外部依赖配置

系统依赖以下关键外部组件：
- **OkHttp**: HTTP客户端，用于调用AI模型API
- **FastJSON**: JSON解析库，处理AI响应
- **MySQL**: 数据存储，持久化估值结果
- **MyBatis-Plus**: ORM框架，简化数据库操作

**章节来源**
- [application.yml:38-42](file://backend/src/main/resources/application.yml#L38-L42)

## 性能考虑

### 并发处理
- 所有估值操作使用事务确保数据一致性
- AI评估调用具有超时控制（连接30秒，读取60秒）
- Mock模式避免外部依赖，提升开发效率

### 缓存策略
- 当前实现未包含缓存机制
- 建议在生产环境考虑添加Redis缓存
- 缓存键建议使用: `valuation:result:{conversationId}`

### 错误处理
- AI接口调用失败会抛出运行时异常
- 数据库操作异常会回滚事务
- 参数校验失败会立即返回错误

## 故障排除指南

### 常见问题及解决方案

#### AI接口调用失败
**症状**: `AI估值接口请求失败: {code}`
**原因**: 
- API密钥配置错误
- 网络连接问题
- AI模型API不可用

**解决方法**:
1. 检查 `ai.valuation.api-key` 配置
2. 验证网络连接
3. 确认AI服务可用性

#### 估值记录不存在
**症状**: `估值记录不存在`
**原因**: 
- 对话ID无效
- 用户权限不足
- 估值流程未完成

**解决方法**:
1. 验证对话ID有效性
2. 确认用户身份认证
3. 检查对话状态是否为已估值

#### Mock模式配置问题
**症状**: 评分结果不符合预期
**原因**: 
- Mock模式未正确启用
- 配置参数错误

**解决方法**:
1. 检查 `app.mock-mode: true`
2. 验证评分范围配置

**章节来源**
- [AiValuationUtil.java:91-104](file://backend/src/main/java/com/aidata/util/AiValuationUtil.java#L91-L104)
- [ValuationServiceImpl.java:78-80](file://backend/src/main/java/com/aidata/service/impl/ValuationServiceImpl.java#L78-L80)

## 结论

估值系统提供了完整的AI对话数据质量评估解决方案，具有以下特点：

1. **模块化设计**: 清晰的分层架构，职责分离明确
2. **灵活配置**: 支持Mock模式和真实AI模型切换
3. **状态管理**: 完善的状态流转机制
4. **扩展性强**: 易于添加新的评分维度和评估模型

系统适用于AI对话数据的商业化应用，能够帮助用户准确评估数据价值并制定合理的定价策略。

## 附录

### API接口规范

#### AI估值创建接口
- **URL**: `POST /api/valuation/create/{conversationId}`
- **认证**: 需要用户登录
- **响应**: `ResultVO<ValuationResultVO>`
- **状态码**: 200成功，500服务器错误

#### 估值结果查询接口
- **URL**: `GET /api/valuation/{conversationId}`
- **认证**: 需要用户登录
- **响应**: `ResultVO<ValuationResultVO>`
- **状态码**: 200成功，500服务器错误

#### 估值确认接口
- **URL**: `POST /api/valuation/confirm`
- **认证**: 需要用户登录
- **请求体**: `ValuationConfirmDTO`
- **响应**: `ResultVO<Void>`
- **状态码**: 200成功，500服务器错误

### 配置参数说明

| 参数名 | 类型 | 默认值 | 说明 |
|--------|------|--------|------|
| `app.mock-mode` | Boolean | false | 是否启用Mock模式 |
| `ai.valuation.api-key` | String | 无 | AI模型API密钥 |
| `ai.valuation.api-url` | String | `https://api.deepseek.com/chat/completions` | AI模型API地址 |
| `ai.valuation.model` | String | `deepseek-chat` | AI模型名称 |

### 请求示例

#### 创建AI估值请求
```json
{
  "conversationId": 123,
  "accepted": true
}
```

#### 估值确认响应
```json
{
  "code": 200,
  "message": "success",
  "data": null
}
```

**章节来源**
- [application.yml:4-5](file://backend/src/main/resources/application.yml#L4-L5)
- [application.yml:38-42](file://backend/src/main/resources/application.yml#L38-L42)