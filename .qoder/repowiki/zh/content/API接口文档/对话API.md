# 对话API

<cite>
**本文引用的文件**
- [ConversationController.java](file://backend/src/main/java/com/aidata/controller/ConversationController.java)
- [ConversationService.java](file://backend/src/main/java/com/aidata/service/ConversationService.java)
- [ConversationServiceImpl.java](file://backend/src/main/java/com/aidata/service/impl/ConversationServiceImpl.java)
- [ConversationUploadDTO.java](file://backend/src/main/java/com/aidata/dto/ConversationUploadDTO.java)
- [ConversationVO.java](file://backend/src/main/java/com/aidata/vo/ConversationVO.java)
- [ValuationResultVO.java](file://backend/src/main/java/com/aidata/vo/ValuationResultVO.java)
- [Conversation.java](file://backend/src/main/java/com/aidata/entity/Conversation.java)
- [ConversationRound.java](file://backend/src/main/java/com/aidata/entity/ConversationRound.java)
- [ConversationStatus.java](file://backend/src/main/java/com/aidata/enums/ConversationStatus.java)
- [UploadType.java](file://backend/src/main/java/com/aidata/enums/UploadType.java)
- [ConversationMapper.java](file://backend/src/main/java/com/aidata/mapper/ConversationMapper.java)
- [ConversationRoundMapper.java](file://backend/src/main/java/com/aidata/mapper/ConversationRoundMapper.java)
- [DesensitizationUtil.java](file://backend/src/main/java/com/aidata/util/DesensitizationUtil.java)
- [JwtInterceptor.java](file://backend/src/main/java/com/aidata/config/JwtInterceptor.java)
- [GlobalExceptionHandler.java](file://backend/src/main/java/com/aidata/config/GlobalExceptionHandler.java)
- [application.yml](file://backend/src/main/resources/application.yml)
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
本文件面向“对话API”的使用与集成，覆盖以下接口：
- 对话上传接口：POST /api/conversation/upload
- 对话列表接口：GET /api/conversation/list
- 对话详情接口：GET /api/conversation/{id}

文档重点说明：
- 对话上传参数结构与解析规则
- 对话状态管理与流转
- 列表查询与详情返回结构
- 请求与响应示例路径、错误处理策略

## 项目结构
后端采用Spring Boot + MyBatis-Plus架构，按职责分层组织：
- 控制器层：接收HTTP请求，注入用户上下文，调用服务层
- 服务层：业务逻辑编排，数据转换与持久化
- 数据访问层：MyBatis Mapper封装数据库操作
- 实体与VO：数据模型与对外输出模型
- 配置与工具：JWT拦截、全局异常处理、敏感信息脱敏

```mermaid
graph TB
subgraph "控制器层"
C1["ConversationController"]
end
subgraph "服务层"
S1["ConversationServiceImpl"]
end
subgraph "数据访问层"
M1["ConversationMapper"]
M2["ConversationRoundMapper"]
end
subgraph "实体与模型"
E1["Conversation"]
E2["ConversationRound"]
V1["ConversationVO"]
V2["ValuationResultVO"]
D1["ConversationUploadDTO"]
end
subgraph "配置与工具"
Z1["JwtInterceptor"]
Z2["GlobalExceptionHandler"]
U1["DesensitizationUtil"]
end
C1 --> S1
S1 --> M1
S1 --> M2
S1 --> U1
S1 --> V1
S1 --> V2
S1 --> D1
C1 --> Z1
C1 --> Z2
M1 --> E1
M2 --> E2
```

图表来源
- [ConversationController.java:13-37](file://backend/src/main/java/com/aidata/controller/ConversationController.java#L13-L37)
- [ConversationServiceImpl.java:28-76](file://backend/src/main/java/com/aidata/service/impl/ConversationServiceImpl.java#L28-L76)
- [ConversationMapper.java:12-15](file://backend/src/main/java/com/aidata/mapper/ConversationMapper.java#L12-L15)
- [ConversationRoundMapper.java:12-15](file://backend/src/main/java/com/aidata/mapper/ConversationRoundMapper.java#L12-L15)
- [Conversation.java:11-29](file://backend/src/main/java/com/aidata/entity/Conversation.java#L11-L29)
- [ConversationRound.java:10-21](file://backend/src/main/java/com/aidata/entity/ConversationRound.java#L10-L21)
- [ConversationVO.java:8-28](file://backend/src/main/java/com/aidata/vo/ConversationVO.java#L8-L28)
- [ValuationResultVO.java:8-23](file://backend/src/main/java/com/aidata/vo/ValuationResultVO.java#L8-L23)
- [ConversationUploadDTO.java:5-11](file://backend/src/main/java/com/aidata/dto/ConversationUploadDTO.java#L5-L11)
- [JwtInterceptor.java:14-35](file://backend/src/main/java/com/aidata/config/JwtInterceptor.java#L14-L35)
- [GlobalExceptionHandler.java:8-23](file://backend/src/main/java/com/aidata/config/GlobalExceptionHandler.java#L8-L23)
- [DesensitizationUtil.java:5-34](file://backend/src/main/java/com/aidata/util/DesensitizationUtil.java#L5-L34)

章节来源
- [ConversationController.java:13-37](file://backend/src/main/java/com/aidata/controller/ConversationController.java#L13-L37)
- [application.yml:1-42](file://backend/src/main/resources/application.yml#L1-L42)

## 核心组件
- 接口控制器：负责路由与鉴权上下文注入
- 服务实现：完成对话解析、脱敏、持久化与VO转换
- 数据模型：Conversation、ConversationRound
- 输出模型：ConversationVO、ValuationResultVO
- 枚举：对话状态、上传类型
- 工具：脱敏工具
- 拦截器与异常：统一鉴权与异常处理

章节来源
- [ConversationService.java:8-15](file://backend/src/main/java/com/aidata/service/ConversationService.java#L8-L15)
- [ConversationServiceImpl.java:28-76](file://backend/src/main/java/com/aidata/service/impl/ConversationServiceImpl.java#L28-L76)
- [Conversation.java:11-29](file://backend/src/main/java/com/aidata/entity/Conversation.java#L11-L29)
- [ConversationRound.java:10-21](file://backend/src/main/java/com/aidata/entity/ConversationRound.java#L10-L21)
- [ConversationVO.java:8-28](file://backend/src/main/java/com/aidata/vo/ConversationVO.java#L8-L28)
- [ValuationResultVO.java:8-23](file://backend/src/main/java/com/aidata/vo/ValuationResultVO.java#L8-L23)
- [ConversationStatus.java:3-8](file://backend/src/main/java/com/aidata/enums/ConversationStatus.java#L3-L8)
- [UploadType.java:3-6](file://backend/src/main/java/com/aidata/enums/UploadType.java#L3-L6)
- [DesensitizationUtil.java:5-34](file://backend/src/main/java/com/aidata/util/DesensitizationUtil.java#L5-L34)
- [JwtInterceptor.java:14-35](file://backend/src/main/java/com/aidata/config/JwtInterceptor.java#L14-L35)
- [GlobalExceptionHandler.java:8-23](file://backend/src/main/java/com/aidata/config/GlobalExceptionHandler.java#L8-L23)

## 架构总览
对话API遵循标准的MVC与分层架构，请求通过JWT拦截器校验后进入控制器，控制器调用服务层，服务层完成业务处理与数据转换，最终以ResultVO封装返回。

```mermaid
sequenceDiagram
participant Client as "客户端"
participant Interceptor as "JwtInterceptor"
participant Controller as "ConversationController"
participant Service as "ConversationServiceImpl"
participant Mapper as "ConversationMapper/ConversationRoundMapper"
participant Util as "DesensitizationUtil"
Client->>Interceptor : "携带Authorization请求"
Interceptor-->>Client : "鉴权失败则返回401"
Interceptor->>Controller : "注入userId并放行"
Controller->>Service : "upload/list/detail(userId, dto/id)"
Service->>Util : "脱敏原始内容"
Service->>Mapper : "插入/查询对话与轮次"
Mapper-->>Service : "持久化结果"
Service-->>Controller : "转换为ConversationVO"
Controller-->>Client : "ResultVO包裹响应"
```

图表来源
- [JwtInterceptor.java:20-35](file://backend/src/main/java/com/aidata/config/JwtInterceptor.java#L20-L35)
- [ConversationController.java:20-36](file://backend/src/main/java/com/aidata/controller/ConversationController.java#L20-L36)
- [ConversationServiceImpl.java:45-76](file://backend/src/main/java/com/aidata/service/impl/ConversationServiceImpl.java#L45-L76)
- [ConversationMapper.java:12-15](file://backend/src/main/java/com/aidata/mapper/ConversationMapper.java#L12-L15)
- [ConversationRoundMapper.java:12-15](file://backend/src/main/java/com/aidata/mapper/ConversationRoundMapper.java#L12-L15)
- [DesensitizationUtil.java:13-23](file://backend/src/main/java/com/aidata/util/DesensitizationUtil.java#L13-L23)

## 详细组件分析

### 接口定义与鉴权
- 路由前缀：/api/conversation
- 鉴权方式：请求头携带Authorization: Bearer <token>，拦截器校验并注入userId
- 返回格式：统一ResultVO包装

章节来源
- [ConversationController.java:13-37](file://backend/src/main/java/com/aidata/controller/ConversationController.java#L13-L37)
- [JwtInterceptor.java:20-35](file://backend/src/main/java/com/aidata/config/JwtInterceptor.java#L20-L35)

### 对话上传接口
- 方法与路径：POST /api/conversation/upload
- 请求体：ConversationUploadDTO
- 响应体：ResultVO<ConversationVO>

参数结构（ConversationUploadDTO）
- 字段
  - title：字符串，可选；若为空将自动生成标题
  - aiPlatform：字符串，AI平台标识
  - uploadType：整数，上传类型枚举值
  - content：字符串，对话内容（支持多行，自动解析轮次）
- 默认行为
  - uploadType默认为文本粘贴
  - status初始为待估值
  - isDesensitized初始为未脱敏
  - 原始内容进行脱敏处理存储于desensitizedContent
- 解析规则
  - 自动识别角色：用户/助手（不区分大小写，支持多种前缀）
  - 按行解析，遇到新角色时保存当前轮次
  - 生成轮次列表并持久化
- 用户统计
  - 成功上传后更新用户上传次数

```mermaid
flowchart TD
Start(["开始"]) --> ParseDTO["读取请求体<br/>ConversationUploadDTO"]
ParseDTO --> GenTitle["若title为空则生成标题"]
GenTitle --> BuildEntity["构建Conversation实体<br/>设置aiPlatform/uploadType/status等"]
BuildEntity --> Desens["对content执行脱敏"]
Desens --> InsertConv["插入对话记录"]
InsertConv --> ParseRounds["解析轮次<br/>按行识别角色并分段"]
ParseRounds --> SaveRounds["批量插入轮次"]
SaveRounds --> UpdateUser["更新用户上传计数"]
UpdateUser --> ToVO["转换为ConversationVO"]
ToVO --> End(["结束"])
```

图表来源
- [ConversationServiceImpl.java:45-76](file://backend/src/main/java/com/aidata/service/impl/ConversationServiceImpl.java#L45-L76)
- [ConversationServiceImpl.java:109-170](file://backend/src/main/java/com/aidata/service/impl/ConversationServiceImpl.java#L109-L170)
- [DesensitizationUtil.java:13-23](file://backend/src/main/java/com/aidata/util/DesensitizationUtil.java#L13-L23)
- [Conversation.java:11-29](file://backend/src/main/java/com/aidata/entity/Conversation.java#L11-L29)
- [ConversationRound.java:10-21](file://backend/src/main/java/com/aidata/entity/ConversationRound.java#L10-L21)

章节来源
- [ConversationUploadDTO.java:5-11](file://backend/src/main/java/com/aidata/dto/ConversationUploadDTO.java#L5-L11)
- [ConversationServiceImpl.java:45-76](file://backend/src/main/java/com/aidata/service/impl/ConversationServiceImpl.java#L45-L76)
- [ConversationServiceImpl.java:109-170](file://backend/src/main/java/com/aidata/service/impl/ConversationServiceImpl.java#L109-L170)
- [DesensitizationUtil.java:13-23](file://backend/src/main/java/com/aidata/util/DesensitizationUtil.java#L13-L23)

### 对话列表接口
- 方法与路径：GET /api/conversation/list
- 查询条件：仅查询当前用户（由拦截器注入的userId）下的对话
- 排序：按创建时间倒序
- 返回：ResultVO<List<ConversationVO>>

章节来源
- [ConversationController.java:26-30](file://backend/src/main/java/com/aidata/controller/ConversationController.java#L26-L30)
- [ConversationServiceImpl.java:78-88](file://backend/src/main/java/com/aidata/service/impl/ConversationServiceImpl.java#L78-L88)
- [ConversationMapper.java:12-15](file://backend/src/main/java/com/aidata/mapper/ConversationMapper.java#L12-L15)

### 对话详情接口
- 方法与路径：GET /api/conversation/{id}
- 参数：路径变量id（对话ID）
- 校验：仅允许查询当前用户所属的对话
- 返回：ResultVO<ConversationVO>

章节来源
- [ConversationController.java:32-36](file://backend/src/main/java/com/aidata/controller/ConversationController.java#L32-L36)
- [ConversationServiceImpl.java:90-98](file://backend/src/main/java/com/aidata/service/impl/ConversationServiceImpl.java#L90-L98)
- [ConversationRoundMapper.java:12-15](file://backend/src/main/java/com/aidata/mapper/ConversationRoundMapper.java#L12-L15)

### 对话状态管理
- 状态枚举（代码侧）
  - 待估值：PENDING_VALUATION
  - 已估值：VALUATED
  - 已上架：ON_SALE
  - 已售出：SOLD
  - 已下架：OFF_SALE
- VO层描述
  - status：状态码
  - statusDesc：状态中文描述

```mermaid
stateDiagram-v2
[*] --> 待估值
待估值 --> 已估值 : "完成估值"
已估值 --> 已上架 : "上架"
已上架 --> 已售出 : "售出"
已售出 --> 已下架 : "下架"
已上架 --> 已下架 : "下架"
```

图表来源
- [ConversationStatus.java:3-8](file://backend/src/main/java/com/aidata/enums/ConversationStatus.java#L3-L8)
- [ConversationVO.java:15-20](file://backend/src/main/java/com/aidata/vo/ConversationVO.java#L15-L20)

章节来源
- [ConversationStatus.java:3-8](file://backend/src/main/java/com/aidata/enums/ConversationStatus.java#L3-L8)
- [ConversationVO.java:15-20](file://backend/src/main/java/com/aidata/vo/ConversationVO.java#L15-L20)

### 上传类型与描述
- 类型枚举（代码侧）
  - 文本粘贴：TEXT
  - 截图OCR：OCR
  - 文件导入：FILE
- VO层描述
  - uploadType：类型码
  - uploadTypeDesc：类型中文描述

章节来源
- [UploadType.java:3-6](file://backend/src/main/java/com/aidata/enums/UploadType.java#L3-L6)
- [ConversationVO.java:14-20](file://backend/src/main/java/com/aidata/vo/ConversationVO.java#L14-L20)

### 数据模型与VO结构
- 实体模型
  - Conversation：对话主表，包含用户ID、标题、平台、类型、状态、是否脱敏、创建时间等
  - ConversationRound：对话轮次明细，包含轮次号、角色、内容
- VO模型
  - ConversationVO：对外输出，包含轮次列表、估值结果、状态/类型描述等
  - ValuationResultVO：估值结果，包含各项评分、总分、预估价格、状态等

```mermaid
erDiagram
CONVERSATION {
bigint id PK
bigint user_id
varchar title
varchar ai_platform
int upload_type
int status
int is_desensitized
datetime created_at
datetime updated_at
}
CONVERSATION_ROUND {
bigint id PK
bigint conversation_id FK
int round_no
varchar role
varchar content
datetime created_at
}
CONVERSATION ||--o{ CONVERSATION_ROUND : "包含"
```

图表来源
- [Conversation.java:11-29](file://backend/src/main/java/com/aidata/entity/Conversation.java#L11-L29)
- [ConversationRound.java:10-21](file://backend/src/main/java/com/aidata/entity/ConversationRound.java#L10-L21)

章节来源
- [Conversation.java:11-29](file://backend/src/main/java/com/aidata/entity/Conversation.java#L11-L29)
- [ConversationRound.java:10-21](file://backend/src/main/java/com/aidata/entity/ConversationRound.java#L10-L21)
- [ConversationVO.java:8-28](file://backend/src/main/java/com/aidata/vo/ConversationVO.java#L8-L28)
- [ValuationResultVO.java:8-23](file://backend/src/main/java/com/aidata/vo/ValuationResultVO.java#L8-L23)

### 敏感信息脱敏
- 规则：对手机号、邮箱、身份证、银行卡、中文姓名等进行脱敏
- 存储：原始内容与脱敏后内容分别保存，isDesensitized用于标记

章节来源
- [DesensitizationUtil.java:13-23](file://backend/src/main/java/com/aidata/util/DesensitizationUtil.java#L13-L23)
- [ConversationServiceImpl.java:57-59](file://backend/src/main/java/com/aidata/service/impl/ConversationServiceImpl.java#L57-L59)
- [Conversation.java:21-24](file://backend/src/main/java/com/aidata/entity/Conversation.java#L21-L24)

### 错误处理与鉴权
- 鉴权失败：返回401并以ResultVO.error格式提示
- 运行时异常：统一捕获并返回错误消息
- 业务异常：如对话不存在，抛出运行时异常，由全局异常处理器返回

章节来源
- [JwtInterceptor.java:20-35](file://backend/src/main/java/com/aidata/config/JwtInterceptor.java#L20-L35)
- [GlobalExceptionHandler.java:12-22](file://backend/src/main/java/com/aidata/config/GlobalExceptionHandler.java#L12-L22)
- [ConversationServiceImpl.java:93-95](file://backend/src/main/java/com/aidata/service/impl/ConversationServiceImpl.java#L93-L95)

## 依赖分析
- 控制器依赖服务接口，服务实现依赖Mapper与工具类
- VO转换在服务层完成，避免控制器直接映射复杂逻辑
- 枚举用于状态与类型的统一表达，便于前后端约定

```mermaid
graph LR
Controller["ConversationController"] --> Service["ConversationService"]
ServiceImpl["ConversationServiceImpl"] --> MapperC["ConversationMapper"]
ServiceImpl --> MapperR["ConversationRoundMapper"]
ServiceImpl --> UtilD["DesensitizationUtil"]
ServiceImpl --> VO["ConversationVO"]
VO --> EnumS["ConversationStatus"]
VO --> EnumU["UploadType"]
```

图表来源
- [ConversationController.java:17-18](file://backend/src/main/java/com/aidata/controller/ConversationController.java#L17-L18)
- [ConversationService.java:8-15](file://backend/src/main/java/com/aidata/service/ConversationService.java#L8-L15)
- [ConversationServiceImpl.java:31-38](file://backend/src/main/java/com/aidata/service/impl/ConversationServiceImpl.java#L31-L38)
- [ConversationMapper.java:12-15](file://backend/src/main/java/com/aidata/mapper/ConversationMapper.java#L12-L15)
- [ConversationRoundMapper.java:12-15](file://backend/src/main/java/com/aidata/mapper/ConversationRoundMapper.java#L12-L15)
- [DesensitizationUtil.java:5-34](file://backend/src/main/java/com/aidata/util/DesensitizationUtil.java#L5-L34)
- [ConversationVO.java:8-28](file://backend/src/main/java/com/aidata/vo/ConversationVO.java#L8-L28)
- [ConversationStatus.java:3-8](file://backend/src/main/java/com/aidata/enums/ConversationStatus.java#L3-L8)
- [UploadType.java:3-6](file://backend/src/main/java/com/aidata/enums/UploadType.java#L3-L6)

## 性能考虑
- 批量插入：轮次解析完成后一次性批量插入，减少往返
- 流式转换：列表查询使用流式转换VO，避免中间集合膨胀
- 索引建议：对conversation.user_id与conversation_round.conversation_id建立索引
- 分页建议：当前实现未内置分页，可在服务层增加分页参数以适配大数据量场景

## 故障排查指南
- 鉴权失败
  - 现象：返回401且提示请先登录或登录已过期
  - 处理：确认Authorization头格式为Bearer <token>，检查token有效性
- 对话不存在
  - 现象：抛出运行时异常，被全局异常处理器转为错误响应
  - 处理：确认传入的对话ID属于当前用户
- 上传内容解析异常
  - 现象：轮次解析不正确或缺失
  - 处理：确保内容按“角色: 内容”格式书写，避免混杂其他无关文本

章节来源
- [JwtInterceptor.java:20-35](file://backend/src/main/java/com/aidata/config/JwtInterceptor.java#L20-L35)
- [GlobalExceptionHandler.java:12-22](file://backend/src/main/java/com/aidata/config/GlobalExceptionHandler.java#L12-L22)
- [ConversationServiceImpl.java:93-95](file://backend/src/main/java/com/aidata/service/impl/ConversationServiceImpl.java#L93-L95)
- [ConversationServiceImpl.java:109-170](file://backend/src/main/java/com/aidata/service/impl/ConversationServiceImpl.java#L109-L170)

## 结论
对话API提供了从上传、解析、脱敏到查询与详情展示的完整链路。通过清晰的状态机与枚举约定，配合统一的鉴权与异常处理机制，能够稳定支撑业务扩展。建议在后续版本中引入分页与更丰富的筛选条件，以提升大规模数据场景下的可用性。

## 附录

### 请求与响应示例（示例路径）
- 上传对话
  - 请求示例：[示例请求:5-11](file://backend/src/main/java/com/aidata/dto/ConversationUploadDTO.java#L5-L11)
  - 响应示例：[示例响应:8-28](file://backend/src/main/java/com/aidata/vo/ConversationVO.java#L8-L28)
- 获取列表
  - 请求示例：[示例请求:26-30](file://backend/src/main/java/com/aidata/controller/ConversationController.java#L26-L30)
  - 响应示例：[示例响应:8-28](file://backend/src/main/java/com/aidata/vo/ConversationVO.java#L8-L28)
- 获取详情
  - 请求示例：[示例请求:32-36](file://backend/src/main/java/com/aidata/controller/ConversationController.java#L32-L36)
  - 响应示例：[示例响应:8-28](file://backend/src/main/java/com/aidata/vo/ConversationVO.java#L8-L28)

### 错误码与消息
- 鉴权失败：401，请先登录
- 登录过期：401，登录已过期，请重新登录
- 系统繁忙：统一错误消息，提示稍后再试

章节来源
- [JwtInterceptor.java:20-35](file://backend/src/main/java/com/aidata/config/JwtInterceptor.java#L20-L35)
- [GlobalExceptionHandler.java:12-22](file://backend/src/main/java/com/aidata/config/GlobalExceptionHandler.java#L12-L22)