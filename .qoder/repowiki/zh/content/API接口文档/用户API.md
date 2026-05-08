# 用户API

<cite>
**本文档引用的文件**
- [UserController.java](file://backend/src/main/java/com/aidata/controller/UserController.java)
- [UserService.java](file://backend/src/main/java/com/aidata/service/UserService.java)
- [UserServiceImpl.java](file://backend/src/main/java/com/aidata/service/impl/UserServiceImpl.java)
- [WxLoginDTO.java](file://backend/src/main/java/com/aidata/dto/WxLoginDTO.java)
- [UserVO.java](file://backend/src/main/java/com/aidata/vo/UserVO.java)
- [User.java](file://backend/src/main/java/com/aidata/entity/User.java)
- [ResultVO.java](file://backend/src/main/java/com/aidata/vo/ResultVO.java)
- [JwtUtil.java](file://backend/src/main/java/com/aidata/util/JwtUtil.java)
- [JwtInterceptor.java](file://backend/src/main/java/com/aidata/config/JwtInterceptor.java)
- [WxApiUtil.java](file://backend/src/main/java/com/aidata/util/WxApiUtil.java)
- [application.yml](file://backend/src/main/resources/application.yml)
</cite>

## 目录
1. [简介](#简介)
2. [项目结构](#项目结构)
3. [核心组件](#核心组件)
4. [架构概览](#架构概览)
5. [详细接口文档](#详细接口文档)
6. [依赖关系分析](#依赖关系分析)
7. [性能考虑](#性能考虑)
8. [故障排除指南](#故障排除指南)
9. [结论](#结论)

## 简介

本文件为AI数据交易平台的用户相关API接口详细文档。该系统基于Spring Boot开发，提供了完整的用户身份认证、信息管理和钱包功能。文档涵盖了微信登录、测试登录、用户信息查询和更新等核心功能，详细说明了每个接口的HTTP方法、URL路径、请求参数、响应格式以及JWT认证机制。

## 项目结构

系统采用标准的分层架构设计，主要分为以下层次：

```mermaid
graph TB
subgraph "表现层 (Controller)"
UC[UserController]
end
subgraph "业务逻辑层 (Service)"
USI[UserServiceImpl]
USI --> UI[UserService]
end
subgraph "数据访问层 (Mapper)"
UM[UserMapper]
end
subgraph "实体模型层"
UE[User]
UVO[UserVO]
WDTO[WxLoginDTO]
end
subgraph "工具层"
JWU[JwtUtil]
WXU[WxApiUtil]
end
UC --> USI
USI --> UM
USI --> JWU
USI --> WXU
UM --> UE
USI --> UVO
UC --> WDTO
```

**图表来源**
- [UserController.java:14-44](file://backend/src/main/java/com/aidata/controller/UserController.java#L14-L44)
- [UserServiceImpl.java:22-127](file://backend/src/main/java/com/aidata/service/impl/UserServiceImpl.java#L22-L127)

**章节来源**
- [UserController.java:1-44](file://backend/src/main/java/com/aidata/controller/UserController.java#L1-L44)
- [UserServiceImpl.java:1-127](file://backend/src/main/java/com/aidata/service/impl/UserServiceImpl.java#L1-L127)

## 核心组件

### 控制器层
- **UserController**: 处理所有用户相关的HTTP请求，提供RESTful API接口
- **JwtInterceptor**: 全局JWT认证拦截器，自动验证用户身份

### 服务层
- **UserService**: 用户服务接口定义
- **UserServiceImpl**: 用户服务实现类，包含业务逻辑处理

### 数据传输对象
- **WxLoginDTO**: 微信登录请求参数封装
- **UserVO**: 用户信息响应数据传输对象

### 工具类
- **JwtUtil**: JWT令牌生成和验证工具
- **WxApiUtil**: 微信API调用工具

**章节来源**
- [UserController.java:14-44](file://backend/src/main/java/com/aidata/controller/UserController.java#L14-L44)
- [UserService.java:9-19](file://backend/src/main/java/com/aidata/service/UserService.java#L9-L19)
- [UserServiceImpl.java:22-127](file://backend/src/main/java/com/aidata/service/impl/UserServiceImpl.java#L22-L127)

## 架构概览

系统采用经典的MVC架构模式，结合JWT认证机制实现安全的用户管理：

```mermaid
sequenceDiagram
participant Client as 客户端
participant Controller as UserController
participant Service as UserServiceImpl
participant Mapper as UserMapper
participant DB as MySQL数据库
participant JWT as JwtUtil
Client->>Controller : POST /api/user/wx-login
Controller->>Service : wxLogin(dto)
Service->>JWT : generateToken(userId)
JWT-->>Service : token
Service->>Mapper : selectOne(queryWrapper)
Mapper->>DB : 查询用户信息
DB-->>Mapper : 用户记录
Mapper-->>Service : 用户对象
Service-->>Controller : 登录结果
Controller-->>Client : {token, user}
Note over Client,JWT : 使用JWT进行后续认证
```

**图表来源**
- [UserController.java:21-24](file://backend/src/main/java/com/aidata/controller/UserController.java#L21-L24)
- [UserServiceImpl.java:37-77](file://backend/src/main/java/com/aidata/service/impl/UserServiceImpl.java#L37-L77)
- [JwtUtil.java:26-35](file://backend/src/main/java/com/aidata/util/JwtUtil.java#L26-L35)

**章节来源**
- [JwtInterceptor.java:15-43](file://backend/src/main/java/com/aidata/config/JwtInterceptor.java#L15-L43)
- [JwtUtil.java:14-58](file://backend/src/main/java/com/aidata/util/JwtUtil.java#L14-L58)

## 详细接口文档

### 微信登录接口

#### 接口描述
通过微信小程序授权码换取用户身份，完成用户登录流程。

#### HTTP请求
- **方法**: POST
- **路径**: `/api/user/wx-login`
- **认证**: 无需登录

#### 请求参数
请求体为JSON格式，包含以下字段：

| 字段名 | 类型 | 必填 | 描述 |
|--------|------|------|------|
| code | string | 是 | 微信小程序授权码 |
| nickname | string | 否 | 用户昵称（可选） |
| avatarUrl | string | 否 | 用户头像URL（可选） |

**请求示例**
```json
{
  "code": "0133K500000000000000000000000000",
  "nickname": "张三",
  "avatarUrl": "https://example.com/avatar.jpg"
}
```

#### 响应格式
响应体为统一的ResultVO格式：

| 字段名 | 类型 | 描述 |
|--------|------|------|
| code | integer | 状态码，200表示成功 |
| message | string | 响应消息 |
| data | object | 实际响应数据 |

data对象包含：

| 字段名 | 类型 | 描述 |
|--------|------|------|
| token | string | JWT认证令牌 |
| user | UserVO | 用户信息对象 |

#### 错误处理
- **400**: 微信授权码无效或过期
- **500**: 微信接口请求异常或服务器内部错误

**章节来源**
- [UserController.java:21-24](file://backend/src/main/java/com/aidata/controller/UserController.java#L21-L24)
- [UserServiceImpl.java:37-77](file://backend/src/main/java/com/aidata/service/impl/UserServiceImpl.java#L37-L77)
- [WxLoginDTO.java:6-10](file://backend/src/main/java/com/aidata/dto/WxLoginDTO.java#L6-L10)

### 测试登录接口

#### 接口描述
用于开发测试环境的快速登录功能。

#### HTTP请求
- **方法**: POST
- **路径**: `/api/user/test-login`
- **认证**: 无需登录

#### 请求参数
无请求参数

#### 响应格式
返回测试用户的登录信息，包含JWT令牌和用户详情。

**请求示例**
```bash
curl -X POST http://localhost:8080/api/user/test-login
```

**响应示例**
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "user": {
      "id": 1,
      "nickname": "测试用户",
      "avatarUrl": null,
      "phone": null,
      "walletBalance": "100.00",
      "totalIncome": "50.00",
      "totalUploads": 3,
      "totalSales": 1
    }
  }
}
```

#### 错误处理
- **500**: 用户创建失败或数据库操作异常

**章节来源**
- [UserController.java:26-29](file://backend/src/main/java/com/aidata/controller/UserController.java#L26-L29)
- [UserServiceImpl.java:79-98](file://backend/src/main/java/com/aidata/service/impl/UserServiceImpl.java#L79-L98)

### 获取用户信息接口

#### 接口描述
获取当前登录用户的详细信息。

#### HTTP请求
- **方法**: GET
- **路径**: `/api/user/info`
- **认证**: 需要JWT令牌

#### 请求头
- **Authorization**: Bearer {token}（必需）

#### 请求参数
无请求参数

#### 响应格式
UserVO对象，包含用户的基本信息和统计数据：

| 字段名 | 类型 | 描述 |
|--------|------|------|
| id | integer | 用户ID |
| nickname | string | 昵称 |
| avatarUrl | string | 头像URL |
| phone | string | 手机号 |
| walletBalance | decimal | 钱包余额 |
| totalIncome | decimal | 总收入 |
| totalUploads | integer | 总上传数 |
| totalSales | integer | 总销量 |

**请求示例**
```bash
curl -X GET http://localhost:8080/api/user/info \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
```

**响应示例**
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 1,
    "nickname": "张三",
    "avatarUrl": "https://example.com/avatar.jpg",
    "phone": "13800000000",
    "walletBalance": "150.00",
    "totalIncome": "80.00",
    "totalUploads": 5,
    "totalSales": 3
  }
}
```

#### 错误处理
- **401**: 未提供有效的Authorization头
- **401**: JWT令牌无效或已过期
- **500**: 用户不存在或数据库查询异常

**章节来源**
- [UserController.java:31-35](file://backend/src/main/java/com/aidata/controller/UserController.java#L31-L35)
- [UserServiceImpl.java:100-107](file://backend/src/main/java/com/aidata/service/impl/UserServiceImpl.java#L100-L107)
- [UserVO.java:8-17](file://backend/src/main/java/com/aidata/vo/UserVO.java#L8-L17)

### 更新用户信息接口

#### 接口描述
更新当前登录用户的个人信息。

#### HTTP请求
- **方法**: PUT
- **路径**: `/api/user/info`
- **认证**: 需要JWT令牌

#### 请求头
- **Authorization**: Bearer {token}（必需）
- **Content-Type**: application/json

#### 请求参数
User实体对象，支持更新以下字段：

| 字段名 | 类型 | 描述 |
|--------|------|------|
| nickname | string | 昵称 |
| avatarUrl | string | 头像URL |
| phone | string | 手机号 |

**请求示例**
```json
{
  "nickname": "李四",
  "avatarUrl": "https://example.com/new-avatar.jpg",
  "phone": "13900000000"
}
```

#### 响应格式
统一的ResultVO格式，成功时返回空数据。

**响应示例**
```json
{
  "code": 200,
  "message": "success",
  "data": null
}
```

#### 错误处理
- **401**: 未提供有效的Authorization头
- **401**: JWT令牌无效或已过期
- **500**: 用户不存在或数据库更新异常

**章节来源**
- [UserController.java:37-42](file://backend/src/main/java/com/aidata/controller/UserController.java#L37-L42)
- [UserServiceImpl.java:109-119](file://backend/src/main/java/com/aidata/service/impl/UserServiceImpl.java#L109-L119)

## 依赖关系分析

系统各组件之间的依赖关系如下：

```mermaid
classDiagram
class UserController {
+wxLogin(dto) ResultVO
+testLogin() ResultVO
+getUserInfo(request) ResultVO
+updateUserInfo(request, user) ResultVO
}
class UserService {
<<interface>>
+wxLogin(dto) Map
+testLogin() Map
+getUserInfo(userId) UserVO
+updateUserInfo(userId, user) void
}
class UserServiceImpl {
+wxLogin(dto) Map
+testLogin() Map
+getUserInfo(userId) UserVO
+updateUserInfo(userId, user) void
-convertToVO(user) UserVO
}
class JwtInterceptor {
+preHandle(request, response, handler) boolean
-writeError(response, code, message) void
}
class JwtUtil {
+generateToken(userId) String
+getUserIdFromToken(token) Long
+validateToken(token) boolean
}
class WxApiUtil {
+code2Session(code) JSONObject
}
class UserVO {
+Long id
+String nickname
+String avatarUrl
+String phone
+BigDecimal walletBalance
+BigDecimal totalIncome
+Integer totalUploads
+Integer totalSales
}
class WxLoginDTO {
+String code
+String nickname
+String avatarUrl
}
UserController --> UserService : 依赖
UserServiceImpl ..|> UserService : 实现
UserServiceImpl --> JwtUtil : 使用
UserServiceImpl --> WxApiUtil : 使用
JwtInterceptor --> JwtUtil : 使用
UserServiceImpl --> UserVO : 返回
UserController --> WxLoginDTO : 接收
```

**图表来源**
- [UserController.java:14-44](file://backend/src/main/java/com/aidata/controller/UserController.java#L14-L44)
- [UserService.java:9-19](file://backend/src/main/java/com/aidata/service/UserService.java#L9-L19)
- [UserServiceImpl.java:22-127](file://backend/src/main/java/com/aidata/service/impl/UserServiceImpl.java#L22-L127)
- [JwtInterceptor.java:15-43](file://backend/src/main/java/com/aidata/config/JwtInterceptor.java#L15-L43)
- [JwtUtil.java:14-58](file://backend/src/main/java/com/aidata/util/JwtUtil.java#L14-L58)
- [WxApiUtil.java:14-43](file://backend/src/main/java/com/aidata/util/WxApiUtil.java#L14-L43)
- [UserVO.java:7-17](file://backend/src/main/java/com/aidata/vo/UserVO.java#L7-L17)
- [WxLoginDTO.java:5-10](file://backend/src/main/java/com/aidata/dto/WxLoginDTO.java#L5-L10)

**章节来源**
- [application.yml:29-36](file://backend/src/main/resources/application.yml#L29-L36)

## 性能考虑

### JWT配置优化
- **令牌有效期**: 默认7天（604800000毫秒），可根据业务需求调整
- **密钥安全性**: 使用配置文件中的密钥，建议在生产环境中使用更安全的密钥管理方案

### 微信API调用
- **超时设置**: 连接超时10秒，读取超时10秒
- **重试机制**: 当前版本未实现自动重试，建议在网络不稳定环境下增加重试逻辑

### 数据库连接
- **连接池**: 使用MyBatis-Plus默认配置
- **查询优化**: 用户信息查询使用主键索引，性能良好

## 故障排除指南

### 常见问题及解决方案

#### JWT认证失败
**症状**: 返回401状态码，提示"请先登录"或"登录已过期"
**原因**:
- 未提供Authorization头
- Authorization头格式不正确（缺少"Bearer "前缀）
- JWT令牌无效或已过期

**解决方案**:
1. 确保请求头格式正确：`Authorization: Bearer {token}`
2. 检查令牌是否在有效期内
3. 重新登录获取新的JWT令牌

#### 微信登录失败
**症状**: 返回微信登录失败错误
**可能原因**:
- 授权码无效或已过期
- 微信API接口调用失败
- 配置文件中的AppID或AppSecret错误

**解决方案**:
1. 检查微信授权码的有效性
2. 验证微信API配置信息
3. 查看服务器网络连接状态

#### 用户信息查询异常
**症状**: 返回用户不存在错误
**原因**:
- 用户ID与JWT令牌不匹配
- 用户已被删除或禁用
- 数据库连接异常

**解决方案**:
1. 确认JWT令牌对应的用户存在
2. 检查用户状态是否正常
3. 验证数据库连接配置

**章节来源**
- [JwtInterceptor.java:20-35](file://backend/src/main/java/com/aidata/config/JwtInterceptor.java#L20-L35)
- [UserServiceImpl.java:103-104](file://backend/src/main/java/com/aidata/service/impl/UserServiceImpl.java#L103-L104)

## 结论

本用户API系统提供了完整的用户身份认证和信息管理功能，具有以下特点：

1. **安全性**: 采用JWT令牌进行无状态认证，支持令牌过期和刷新机制
2. **扩展性**: 基于Spring Boot的模块化设计，易于添加新功能
3. **可靠性**: 包含完善的错误处理和异常捕获机制
4. **易用性**: 统一的响应格式和清晰的接口文档

系统目前支持微信小程序登录和测试环境快速登录，后续可扩展更多第三方登录方式和高级用户管理功能。建议在生产环境中进一步完善令牌管理、日志记录和监控告警等功能。