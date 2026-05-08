# API接口文档

<cite>
**本文引用的文件**
- [AiDataTradeApplication.java](file://backend/src/main/java/com/aidata/AiDataTradeApplication.java)
- [application.yml](file://backend/src/main/resources/application.yml)
- [WebMvcConfig.java](file://backend/src/main/java/com/aidata/config/WebMvcConfig.java)
- [JwtInterceptor.java](file://backend/src/main/java/com/aidata/config/JwtInterceptor.java)
- [JwtUtil.java](file://backend/src/main/java/com/aidata/util/JwtUtil.java)
- [UserController.java](file://backend/src/main/java/com/aidata/controller/UserController.java)
- [ConversationController.java](file://backend/src/main/java/com/aidata/controller/ConversationController.java)
- [ValuationController.java](file://backend/src/main/java/com/aidata/controller/ValuationController.java)
- [UserService.java](file://backend/src/main/java/com/aidata/service/UserService.java)
- [ConversationService.java](file://backend/src/main/java/com/aidata/service/ConversationService.java)
- [ValuationService.java](file://backend/src/main/java/com/aidata/service/ValuationService.java)
- [WxLoginDTO.java](file://backend/src/main/java/com/aidata/dto/WxLoginDTO.java)
- [ConversationUploadDTO.java](file://backend/src/main/java/com/aidata/dto/ConversationUploadDTO.java)
- [ValuationConfirmDTO.java](file://backend/src/main/java/com/aidata/dto/ValuationConfirmDTO.java)
- [User.java](file://backend/src/main/java/com/aidata/entity/User.java)
- [ResultVO.java](file://backend/src/main/java/com/aidata/vo/ResultVO.java)
</cite>

## 目录
1. [简介](#简介)
2. [项目结构](#项目结构)
3. [核心组件](#核心组件)
4. [架构总览](#架构总览)
5. [详细组件分析](#详细组件分析)
6. [依赖分析](#依赖分析)
7. [性能考虑](#性能考虑)
8. [故障排除指南](#故障排除指南)
9. [结论](#结论)
10. [附录](#附录)

## 简介
本项目为“AI对话数据交易平台”，提供基于Spring Boot的后端RESTful API，覆盖用户（微信登录、个人信息、更新）、对话（上传、列表、详情）与估值（创建、结果查询、确认）三大业务域。系统采用JWT进行认证，拦截器统一校验登录状态，返回统一的ResultVO包装格式。

## 项目结构
后端采用标准分层架构：controller（控制器）、service（服务）、mapper（持久层）、entity（实体）、dto（数据传输对象）、vo（视图对象）、config（配置与拦截器）、util（工具类）。应用入口位于AiDataTradeApplication，数据库连接与MyBatis配置在application.yml中。

```mermaid
graph TB
subgraph "配置"
A["application.yml"]
B["WebMvcConfig.java"]
C["JwtInterceptor.java"]
end
subgraph "控制层"
U["UserController.java"]
CON["ConversationController.java"]
VAL["ValuationController.java"]
end
subgraph "服务层"
US["UserService.java"]
COS["ConversationService.java"]
VAS["ValuationService.java"]
end
subgraph "数据模型"
DTO1["WxLoginDTO.java"]
DTO2["ConversationUploadDTO.java"]
DTO3["ValuationConfirmDTO.java"]
ENT["User.java"]
VO1["ResultVO.java"]
end
A --> B --> C
C --> U
C --> CON
C --> VAL
U --> US
CON --> COS
VAL --> VAS
DTO1 --> U
DTO2 --> CON
DTO3 --> VAL
ENT --> US
VO1 --> U
VO1 --> CON
VO1 --> VAL
```

图表来源
- [application.yml:1-42](file://backend/src/main/resources/application.yml#L1-L42)
- [WebMvcConfig.java:1-24](file://backend/src/main/java/com/aidata/config/WebMvcConfig.java#L1-L24)
- [JwtInterceptor.java:1-43](file://backend/src/main/java/com/aidata/config/JwtInterceptor.java#L1-L43)
- [UserController.java:1-44](file://backend/src/main/java/com/aidata/controller/UserController.java#L1-L44)
- [ConversationController.java:1-38](file://backend/src/main/java/com/aidata/controller/ConversationController.java#L1-L38)
- [ValuationController.java:1-36](file://backend/src/main/java/com/aidata/controller/ValuationController.java#L1-L36)
- [UserService.java:1-19](file://backend/src/main/java/com/aidata/service/UserService.java#L1-L19)
- [ConversationService.java:1-16](file://backend/src/main/java/com/aidata/service/ConversationService.java#L1-L16)
- [ValuationService.java](file://backend/src/main/java/com/aidata/service/ValuationService.java)
- [WxLoginDTO.java:1-11](file://backend/src/main/java/com/aidata/dto/WxLoginDTO.java#L1-L11)
- [ConversationUploadDTO.java:1-12](file://backend/src/main/java/com/aidata/dto/ConversationUploadDTO.java#L1-L12)
- [ValuationConfirmDTO.java:1-10](file://backend/src/main/java/com/aidata/dto/ValuationConfirmDTO.java#L1-L10)
- [User.java:1-30](file://backend/src/main/java/com/aidata/entity/User.java#L1-L30)
- [ResultVO.java:1-38](file://backend/src/main/java/com/aidata/vo/ResultVO.java#L1-L38)

章节来源
- [AiDataTradeApplication.java:1-13](file://backend/src/main/java/com/aidata/AiDataTradeApplication.java#L1-L13)
- [application.yml:1-42](file://backend/src/main/resources/application.yml#L1-L42)

## 核心组件
- 统一响应包装：ResultVO提供成功与错误两种静态工厂方法，统一返回code、message与data字段。
- 认证与拦截：JwtInterceptor拦截除特定白名单外的所有/api/**路径，要求请求头携带Bearer Token；JwtUtil负责签发与校验。
- 控制器层：UserController、ConversationController、ValuationController分别暴露REST接口。
- 数据传输对象：WxLoginDTO、ConversationUploadDTO、ValuationConfirmDTO封装请求体参数。
- 实体与视图：User定义用户表结构；各VO用于接口返回。

章节来源
- [ResultVO.java:1-38](file://backend/src/main/java/com/aidata/vo/ResultVO.java#L1-L38)
- [JwtInterceptor.java:1-43](file://backend/src/main/java/com/aidata/config/JwtInterceptor.java#L1-L43)
- [JwtUtil.java:1-58](file://backend/src/main/java/com/aidata/util/JwtUtil.java#L1-L58)
- [UserController.java:1-44](file://backend/src/main/java/com/aidata/controller/UserController.java#L1-L44)
- [ConversationController.java:1-38](file://backend/src/main/java/com/aidata/controller/ConversationController.java#L1-L38)
- [ValuationController.java:1-36](file://backend/src/main/java/com/aidata/controller/ValuationController.java#L1-L36)
- [WxLoginDTO.java:1-11](file://backend/src/main/java/com/aidata/dto/WxLoginDTO.java#L1-L11)
- [ConversationUploadDTO.java:1-12](file://backend/src/main/java/com/aidata/dto/ConversationUploadDTO.java#L1-L12)
- [ValuationConfirmDTO.java:1-10](file://backend/src/main/java/com/aidata/dto/ValuationConfirmDTO.java#L1-L10)
- [User.java:1-30](file://backend/src/main/java/com/aidata/entity/User.java#L1-L30)

## 架构总览
系统通过拦截器统一鉴权，控制器调用对应服务层完成业务处理，服务层与数据库交互，最终以ResultVO统一封装返回。

```mermaid
sequenceDiagram
participant Client as "客户端"
participant Interceptor as "JwtInterceptor"
participant Controller as "UserController/ConversationController/ValuationController"
participant Service as "UserService/ConversationService/ValuationService"
participant Util as "JwtUtil"
participant VO as "ResultVO"
Client->>Interceptor : "请求可能含Authorization"
Interceptor->>Util : "校验Token"
Util-->>Interceptor : "校验结果"
alt "未登录或过期"
Interceptor-->>Client : "401 + ResultVO.error"
else "已登录"
Interceptor->>Controller : "放行并注入userId"
Controller->>Service : "调用业务方法"
Service-->>Controller : "返回业务数据"
Controller->>VO : "封装ResultVO.success"
VO-->>Client : "200 + ResultVO"
end
```

图表来源
- [JwtInterceptor.java:20-35](file://backend/src/main/java/com/aidata/config/JwtInterceptor.java#L20-L35)
- [JwtUtil.java:46-56](file://backend/src/main/java/com/aidata/util/JwtUtil.java#L46-L56)
- [ResultVO.java:12-22](file://backend/src/main/java/com/aidata/vo/ResultVO.java#L12-L22)
- [UserController.java:31-42](file://backend/src/main/java/com/aidata/controller/UserController.java#L31-L42)
- [ConversationController.java:26-36](file://backend/src/main/java/com/aidata/controller/ConversationController.java#L26-L36)
- [ValuationController.java:24-34](file://backend/src/main/java/com/aidata/controller/ValuationController.java#L24-L34)

## 详细组件分析

### 用户相关接口
- 接口目标：微信登录、测试登录、获取用户信息、更新用户信息
- 认证要求：除微信登录与测试登录外，其余接口需携带Authorization: Bearer <token>
- 请求头
  - Content-Type: application/json
  - Authorization: Bearer <token>（非登录接口）
- 响应格式：ResultVO<T>，包含code、message、data

1) 微信登录
- 方法与路径：POST /api/user/wx-login
- 请求体：WxLoginDTO
  - 字段：code、nickname、avatarUrl
- 成功响应：ResultVO<Map<String,Object>>
- 失败响应：ResultVO.error（由拦截器或服务层抛出）

2) 测试登录（开发调试）
- 方法与路径：POST /api/user/test-login
- 请求体：无
- 成功响应：ResultVO<Map<String,Object>>

3) 获取用户信息
- 方法与路径：GET /api/user/info
- 请求头：Authorization: Bearer <token>
- 成功响应：ResultVO<UserVO>

4) 更新用户信息
- 方法与路径：PUT /api/user/info
- 请求头：Authorization: Bearer <token>
- 请求体：User（部分字段可更新）
- 成功响应：ResultVO<Void>

章节来源
- [UserController.java:21-42](file://backend/src/main/java/com/aidata/controller/UserController.java#L21-L42)
- [WxLoginDTO.java:1-11](file://backend/src/main/java/com/aidata/dto/WxLoginDTO.java#L1-L11)
- [User.java:1-30](file://backend/src/main/java/com/aidata/entity/User.java#L1-L30)
- [ResultVO.java:12-22](file://backend/src/main/java/com/aidata/vo/ResultVO.java#L12-L22)

### 对话相关接口
- 接口目标：对话上传、对话列表、对话详情
- 认证要求：均需Authorization: Bearer <token>

1) 对话上传
- 方法与路径：POST /api/conversation/upload
- 请求头：Authorization: Bearer <token>
- 请求体：ConversationUploadDTO
  - 字段：title、aiPlatform、uploadType、content
- 成功响应：ResultVO<ConversationVO>

2) 对话列表
- 方法与路径：GET /api/conversation/list
- 请求头：Authorization: Bearer <token>
- 成功响应：ResultVO<List<ConversationVO>>

3) 对话详情
- 方法与路径：GET /api/conversation/{id}
- 路径参数：id（Long）
- 请求头：Authorization: Bearer <token>
- 成功响应：ResultVO<ConversationVO>

章节来源
- [ConversationController.java:20-36](file://backend/src/main/java/com/aidata/controller/ConversationController.java#L20-L36)
- [ConversationUploadDTO.java:1-12](file://backend/src/main/java/com/aidata/dto/ConversationUploadDTO.java#L1-L12)
- [ResultVO.java:12-22](file://backend/src/main/java/com/aidata/vo/ResultVO.java#L12-L22)

### 估值相关接口
- 接口目标：创建AI估值、查询估值结果、确认估值
- 认证要求：均需Authorization: Bearer <token>

1) 创建AI估值
- 方法与路径：POST /api/valuation/create/{conversationId}
- 路径参数：conversationId（Long）
- 请求头：Authorization: Bearer <token>
- 成功响应：ResultVO<ValuationResultVO>

2) 查询估值结果
- 方法与路径：GET /api/valuation/{conversationId}
- 路径参数：conversationId（Long）
- 成功响应：ResultVO<ValuationResultVO>

3) 确认估值
- 方法与路径：POST /api/valuation/confirm
- 请求头：Authorization: Bearer <token>
- 请求体：ValuationConfirmDTO
  - 字段：conversationId、accepted
- 成功响应：ResultVO<Void>

章节来源
- [ValuationController.java:18-34](file://backend/src/main/java/com/aidata/controller/ValuationController.java#L18-L34)
- [ValuationConfirmDTO.java:1-10](file://backend/src/main/java/com/aidata/dto/ValuationConfirmDTO.java#L1-L10)
- [ResultVO.java:12-22](file://backend/src/main/java/com/aidata/vo/ResultVO.java#L12-L22)

### 认证与拦截流程
- 拦截范围：/api/**（白名单：/api/user/wx-login、/api/user/test-login）
- 校验逻辑：从Header读取Authorization，去除Bearer前缀，调用JwtUtil.validateToken校验；成功则将userId写入request属性
- 错误处理：拦截器直接输出401与ResultVO.error

```mermaid
flowchart TD
Start(["进入拦截器"]) --> ReadHeader["读取Authorization头"]
ReadHeader --> HasToken{"是否以Bearer开头？"}
HasToken --> |否| Write401["返回401 + ResultVO.error"]
HasToken --> |是| Validate["JwtUtil.validateToken(token)"]
Validate --> Valid{"是否有效？"}
Valid --> |否| Write401
Valid --> |是| SetUserId["注入userId到request"]
SetUserId --> Pass(["放行"])
```

图表来源
- [JwtInterceptor.java:21-35](file://backend/src/main/java/com/aidata/config/JwtInterceptor.java#L21-L35)
- [JwtUtil.java:46-56](file://backend/src/main/java/com/aidata/util/JwtUtil.java#L46-L56)

章节来源
- [WebMvcConfig.java:14-22](file://backend/src/main/java/com/aidata/config/WebMvcConfig.java#L14-L22)
- [JwtInterceptor.java:20-41](file://backend/src/main/java/com/aidata/config/JwtInterceptor.java#L20-L41)
- [JwtUtil.java:26-44](file://backend/src/main/java/com/aidata/util/JwtUtil.java#L26-L44)

## 依赖分析
- 配置层：application.yml提供数据库、MyBatis、JWT、微信小程序、AI估值等配置项
- 控制器依赖服务接口，服务实现业务逻辑
- 拦截器依赖JwtUtil进行Token校验
- 统一响应依赖ResultVO

```mermaid
graph LR
CFG["application.yml"] --> MVC["WebMvcConfig.java"]
MVC --> INT["JwtInterceptor.java"]
INT --> UT["JwtUtil.java"]
INT --> CTL["UserController/ConversationController/ValuationController"]
CTL --> SVC["UserService/ConversationService/ValuationService"]
SVC --> DTO["DTOs"]
SVC --> ENT["User.java"]
CTL --> VO["ResultVO.java"]
```

图表来源
- [application.yml:1-42](file://backend/src/main/resources/application.yml#L1-L42)
- [WebMvcConfig.java:9-22](file://backend/src/main/java/com/aidata/config/WebMvcConfig.java#L9-L22)
- [JwtInterceptor.java:14-35](file://backend/src/main/java/com/aidata/config/JwtInterceptor.java#L14-L35)
- [JwtUtil.java:14-56](file://backend/src/main/java/com/aidata/util/JwtUtil.java#L14-L56)
- [UserController.java:14-42](file://backend/src/main/java/com/aidata/controller/UserController.java#L14-L42)
- [ConversationController.java:13-36](file://backend/src/main/java/com/aidata/controller/ConversationController.java#L13-L36)
- [ValuationController.java:11-34](file://backend/src/main/java/com/aidata/controller/ValuationController.java#L11-L34)
- [UserService.java:9-18](file://backend/src/main/java/com/aidata/service/UserService.java#L9-L18)
- [ConversationService.java:8-15](file://backend/src/main/java/com/aidata/service/ConversationService.java#L8-L15)
- [ValuationService.java](file://backend/src/main/java/com/aidata/service/ValuationService.java)
- [WxLoginDTO.java:1-11](file://backend/src/main/java/com/aidata/dto/WxLoginDTO.java#L1-L11)
- [ConversationUploadDTO.java:1-12](file://backend/src/main/java/com/aidata/dto/ConversationUploadDTO.java#L1-L12)
- [ValuationConfirmDTO.java:1-10](file://backend/src/main/java/com/aidata/dto/ValuationConfirmDTO.java#L1-L10)
- [User.java:1-30](file://backend/src/main/java/com/aidata/entity/User.java#L1-L30)
- [ResultVO.java:1-38](file://backend/src/main/java/com/aidata/vo/ResultVO.java#L1-L38)

章节来源
- [application.yml:1-42](file://backend/src/main/resources/application.yml#L1-L42)
- [WebMvcConfig.java:9-22](file://backend/src/main/java/com/aidata/config/WebMvcConfig.java#L9-L22)
- [JwtInterceptor.java:14-35](file://backend/src/main/java/com/aidata/config/JwtInterceptor.java#L14-L35)
- [JwtUtil.java:14-56](file://backend/src/main/java/com/aidata/util/JwtUtil.java#L14-L56)
- [ResultVO.java:12-22](file://backend/src/main/java/com/aidata/vo/ResultVO.java#L12-L22)

## 性能考虑
- 连接池与超时：建议在生产环境配置数据库连接池与查询超时，避免慢查询拖垮服务
- 缓存策略：对高频查询（如对话列表、估值结果）引入Redis缓存，降低数据库压力
- 分页与索引：对话列表建议分页查询并确保必要字段建立索引
- 异步处理：AI估值调用外部API时建议异步化，结合消息队列或定时任务轮询结果
- 压缩与限流：开启Gzip压缩，结合网关或Spring Cloud Gateway做限流与熔断

## 故障排除指南
- 401 未授权
  - 可能原因：缺少Authorization头、Token不是Bearer格式、Token无效或已过期
  - 解决方案：重新登录获取新Token；检查Token有效期；确保请求头格式正确
- 500 服务器内部错误
  - 可能原因：业务异常、数据库异常、外部API调用失败
  - 解决方案：查看服务日志定位异常堆栈；检查数据库连通性；重试或降级处理
- 参数校验失败
  - 可能原因：请求体字段缺失或类型不匹配
  - 解决方案：对照DTO字段清单补齐参数；确保Content-Type为application/json

章节来源
- [JwtInterceptor.java:23-30](file://backend/src/main/java/com/aidata/config/JwtInterceptor.java#L23-L30)
- [ResultVO.java:24-36](file://backend/src/main/java/com/aidata/vo/ResultVO.java#L24-L36)

## 结论
本API体系以清晰的分层架构与统一响应包装为基础，配合JWT拦截器实现安全访问。用户、对话与估值三大模块接口完整，具备良好的扩展性。建议在生产环境中完善缓存、限流与监控体系，持续提升稳定性与性能。

## 附录

### 统一响应格式
- 成功：code=200，message="success"，data为具体业务数据
- 失败：默认code=500，message为错误描述；也可自定义code与message

章节来源
- [ResultVO.java:12-36](file://backend/src/main/java/com/aidata/vo/ResultVO.java#L12-L36)

### 认证与请求头
- 认证方式：JWT（Bearer Token）
- 请求头示例：
  - Authorization: Bearer <token>
  - Content-Type: application/json

章节来源
- [JwtInterceptor.java:22-28](file://backend/src/main/java/com/aidata/config/JwtInterceptor.java#L22-L28)
- [application.yml:34-36](file://backend/src/main/resources/application.yml#L34-L36)

### cURL 示例
以下为典型接口的调用示例（请替换实际值）：
- 获取用户信息
  - curl -X GET http://localhost:8080/api/user/info -H "Authorization: Bearer <token>" -H "Content-Type: application/json"
- 对话上传
  - curl -X POST http://localhost:8080/api/conversation/upload -H "Authorization: Bearer <token>" -H "Content-Type: application/json" -d '{"title":"示例标题","aiPlatform":"平台名称","uploadType":1,"content":"对话内容"}'
- 创建估值
  - curl -X POST http://localhost:8080/api/valuation/create/123 -H "Authorization: Bearer <token>" -H "Content-Type: application/json"
- 查询估值结果
  - curl -X GET http://localhost:8080/api/valuation/123 -H "Authorization: Bearer <token>" -H "Content-Type: application/json"
- 确认可估
  - curl -X POST http://localhost:8080/api/valuation/confirm -H "Authorization: Bearer <token>" -H "Content-Type: application/json" -d '{"conversationId":123,"accepted":true}'

### Postman 集成建议
- 新建集合：AI对话数据交易平台
- 环境变量：
  - host: http://localhost:8080
  - token: <你的JWT Token>
- 全局预请求脚本设置Authorization头：
  - pm.request.headers.add({key:"Authorization", value:"Bearer {{token}}"});
  - pm.request.headers.add({key:"Content-Type", value:"application/json"});
- 各接口导入上述cURL或手动配置请求参数与Headers