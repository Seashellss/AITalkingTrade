# API 文档

> 适用版本：`ai-data-trade-backend` 1.0.x
> 所有业务接口均挂在 `/api` 前缀下，统一返回 `ResultVO` 结构。
> 文档维护规则：新增/修改接口必须同步本文档（见 `docs/TECH_SPEC.md` 第 6 节）。

## 1. 通用约定

### 1.1 统一响应结构

所有 `/api/**` 接口返回如下结构：

```json
{
  "code": 200,
  "message": "success",
  "data": {}
}
```

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| code | int | 业务状态码，见 1.3 |
| message | string | 业务消息或错误说明，成功为 `success` |
| data | object/array/null | 业务数据，可能为对象、数组或 `null` |

`/api/conversation/export/jsonl` 是唯一的二进制下载接口，不走 `ResultVO`，返回 `application/x-ndjson` 字节流，详情见 3.5。

### 1.2 鉴权

- 鉴权方式：`Authorization: Bearer <token>`
- token 在 `/api/user/register`、`/api/user/login`、`/api/user/wx-login`、`/api/user/test-login` 任一接口登录成功后返回
- 默认有效期由 `jwt.expiration` 控制，默认 7 天

以下接口为**公开接口**（无需登录，由 `WebMvcConfig` 显式放行）：

| 方法 | 路径 |
| --- | --- |
| GET | `/` |
| GET | `/health` |
| POST | `/api/user/register` |
| POST | `/api/user/login` |
| POST | `/api/user/wx-login` |
| POST | `/api/user/test-login` |
| GET | `/api/conversation/market` |
| GET | `/api/conversation/market/{id}` |
| GET | `/api/listing/market` |
| GET | `/api/listing/market/{id}` |
| POST | `/api/listing/intent` |

其余 `/api/**` 接口必须携带合法 token，否则返回 `401`。

### 1.3 错误码

| code | 含义 | 触发场景 |
| --- | --- | --- |
| 200 | 成功 | 正常返回 |
| 401 | 未登录 / token 过期 | `Authorization` 缺失、格式错误、签名无效或已过期。响应来自 `JwtInterceptor`，HTTP 状态码也是 401 |
| 404 | 资源不存在 | 请求了不存在的静态资源或路径，由 `GlobalExceptionHandler.handleNoResourceFoundException` 兜底 |
| 500 | 业务异常或系统异常 | 抛出 `BusinessException` 或其它未捕获异常时统一返回 500，`message` 字段携带具体说明（业务异常使用业务消息，系统异常返回 `系统繁忙，请稍后再试`） |

> 当前后端没有更细的业务码分类，所有可预期的业务失败统一走 `BusinessException` → `code=500`。前端通过 `message` 文案区分。

### 1.4 字段命名

- 所有 JSON 字段统一 `camelCase`
- 时间字段统一返回 `LocalDateTime` 的 ISO 字符串（`yyyy-MM-ddTHH:mm:ss`）
- 金额统一使用 `BigDecimal`，序列化为字符串/数字（保留两位小数）
- 枚举字段同时返回数值码（如 `status`）和说明（如 `statusDesc`）

### 1.5 枚举表

`UploadType` (`uploadType` 字段)

| code | 说明 |
| --- | --- |
| 1 | 文本粘贴 |
| 2 | 截图 OCR |
| 3 | 文件导入 |

`ConversationStatus` (`status` 字段)

| code | 说明 |
| --- | --- |
| 0 | 待估值 |
| 1 | 已估值 |
| 2 | 已上架 |
| 3 | 已售出 |
| 4 | 已下架 |

`ValuationStatus` (`status` 字段，估值结果上)

| code | 说明 |
| --- | --- |
| 0 | 待确认 |
| 1 | 用户接受 |
| 2 | 用户拒绝 |

`ListingStatus`

| code | 说明 |
| --- | --- |
| 0 | Draft |
| 1 | Published |
| 2 | Sold |
| 3 | Off Sale |

`PurchaseIntentStatus`

| code | 说明 |
| --- | --- |
| 0 | Pending |
| 1 | Contacted |
| 2 | Closed |
| 3 | Won |

---

## 2. 用户 / 认证

所有用户相关接口路径前缀：`/api/user`。

### 2.1 POST `/api/user/register`

Web 账号注册。注册成功直接返回 token，等同于完成登录。

请求体：

```json
{
  "account": "demarco",
  "password": "secret-pass-1",
  "confirmPassword": "secret-pass-1",
  "nickname": "Demarco"
}
```

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| account | string | 是 | 4-32 位，字母开头，可包含数字和下划线，存储时统一转小写 |
| password | string | 是 | 8-64 位 |
| confirmPassword | string | 是 | 必须与 `password` 完全一致 |
| nickname | string | 否 | 缺省时使用 `account` 作为昵称 |

成功响应：见 2.6 `AuthResultVO`。

常见业务错误（`code=500`）：

- `请输入账号` / `账号需以字母开头，长度 4-32 位，可包含数字和下划线`
- `请输入密码` / `密码长度需在 8 到 64 位之间`
- `两次输入的密码不一致`
- `账号已存在`

### 2.2 POST `/api/user/login`

Web 账号登录。

请求体：

```json
{
  "account": "demarco",
  "password": "secret-pass-1"
}
```

成功响应：见 2.6。

常见业务错误：

- `请输入账号` / `请输入密码`
- `账号或密码错误`
- `账号已被禁用`

### 2.3 POST `/api/user/wx-login`

微信小程序登录。`code` 为 `wx.login()` 返回的 `code`。当 `app.mock-mode=true` 时跳过微信接口并使用模拟 openid。

请求体：

```json
{
  "code": "0a1b2c3d...",
  "nickname": "用户昵称（可选）",
  "avatarUrl": "https://..."
}
```

常见业务错误：

- `微信登录凭证不能为空`
- `微信登录失败: <errmsg>`
- `微信接口请求异常: <io 异常信息>`

### 2.4 POST `/api/user/test-login`

开发期免密登录，每次调用都会创建一个新的临时账号（`demo_xxxx`）并返回 token，钱包 100 元、收入 50 元的演示数据。仅供本地联调，**不要在生产开放访问**（生产应通过网关或拦截器禁用）。

无请求体。成功响应：见 2.6。

### 2.5 GET `/api/user/info`

获取当前登录用户信息。需要 token。

成功响应：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 1,
    "account": "demarco",
    "nickname": "Demarco",
    "avatarUrl": null,
    "phone": null,
    "walletBalance": 0.00,
    "totalIncome": 0.00,
    "totalUploads": 0,
    "totalSales": 0,
    "status": 1
  }
}
```

业务错误：`用户不存在`。

### 2.6 PUT `/api/user/info`

更新当前用户的昵称、头像、手机号（请求体使用 `User` 实体的子集，后端只采纳下列三个字段）。

请求体（`User` 实体的子集，仅以下三个字段被采纳）：

```json
{
  "nickname": "新昵称",
  "avatarUrl": "https://...",
  "phone": "13800000000"
}
```

`data` 返回 `null`。业务错误：`用户不存在`。

### 2.7 `AuthResultVO`

登录类接口（2.1 / 2.2 / 2.3 / 2.4）成功时返回：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "token": "eyJhbGciOi...",
    "user": {
      "id": 1,
      "account": "demarco",
      "nickname": "Demarco",
      "avatarUrl": null,
      "phone": null,
      "walletBalance": 0.00,
      "totalIncome": 0.00,
      "totalUploads": 0,
      "totalSales": 0,
      "status": 1
    }
  }
}
```

---

## 3. 对话 Conversation

路径前缀：`/api/conversation`。

### 3.1 POST `/api/conversation/upload`

上传一条对话。后端会：

1. 按 `uploadType` 路由到对应的预处理器（Claude JSONL / 文件 / OCR / 纯文本）
2. 解析成多轮 `ConversationRound`
3. 生成脱敏文本
4. 异步触发一次 AI 估值（失败不会阻塞上传，但会写 WARN 日志）

请求体：

```json
{
  "title": "Python 异步问题排查",
  "aiPlatform": "ChatGPT",
  "uploadType": 1,
  "content": "user: 我想问 Python 协程\nassistant: 你说得是 asyncio 吗..."
}
```

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| title | string | 否 | 缺省时从内容首段自动生成（截断至 24 字） |
| aiPlatform | string | 否 | 缺省 `Unknown`，用于角色标签自动归一 |
| uploadType | int | 否 | 见 1.5 `UploadType`，缺省为 `1`（文本） |
| content | string | 是 | 原始对话内容；支持 `role: content`、JSON、JSONL、Claude Code 会话 JSONL 等多种结构 |

成功响应：`ConversationVO`（含原文 + 脱敏文 + rounds + 估值）。

业务错误：`请先输入对话内容`。

### 3.2 GET `/api/conversation/list`

当前用户的全部对话（按创建时间倒序），用于"我的"工作台。返回的 VO 不包含 `rounds`，每条携带 `roundCount` 与 `contentPreview`（100 字预览，使用原文）。

### 3.3 GET `/api/conversation/{id}`

当前用户的某条对话详情。返回 `ConversationVO` 全字段，含 `rounds`、`originalContent`、`desensitizedContent`、`valuation`。

业务错误：`对话不存在`（不存在或不属于当前用户）。

### 3.4 GET `/api/conversation/market`（公开）

返回所有状态为 `已上架`（`status=2`）的对话摘要列表。`contentPreview` 使用脱敏文本。

### 3.5 GET `/api/conversation/market/{id}`（公开）

某条市场对话的详情，仅返回脱敏内容，不返回 `rounds` 与 `originalContent`。

业务错误：`对话不存在`（不存在或不在上架状态）。

### 3.6 POST `/api/conversation/export/jsonl`

将一批选中的对话导出为标准化 JSONL。会同步：

- 把 `conversation.last_exported_at` 改为当前时间
- 若 `authorizeForSale=true`，把 `authorized_for_sale=1` 并写 `authorized_at`；否则清空
- 对每条对话保证存在 `ValuationResult`（缺则现场生成）

请求体：

```json
{
  "conversationIds": [1, 2, 3],
  "authorizeForSale": true
}
```

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| conversationIds | long[] | 是 | 至少 1 条；必须全部属于当前用户 |
| authorizeForSale | bool | 否 | 是否同时进行"出售授权"，缺省 false |

**响应**：二进制下载，区别于其他接口。

- HTTP 200
- `Content-Type: application/x-ndjson;charset=UTF-8`
- `Content-Disposition: attachment; filename*=UTF-8''aitalkingtrade-{authorized|private}-{count}-{yyyyMMdd-HHmmss}.jsonl`
- Body：每行一个 JSON 对象，行尾换行：

```json
{
  "conversation_id": "conversation_42",
  "messages": [
    { "role": "user", "content": "...", "timestamp": "2026-05-09T09:41:24Z" },
    { "role": "assistant", "content": "...", "timestamp": "2026-05-09T09:41:25Z" }
  ],
  "metadata": {
    "language": "zh",
    "domain": "coding",
    "quality_score": 0.78,
    "authorized_for_sale": true
  }
}
```

业务错误：

- `请至少选择一条对话记录`
- `部分对话不存在或无权导出`

---

## 4. 估值 Valuation

路径前缀：`/api/valuation`。

### 4.1 POST `/api/valuation/create/{conversationId}`

为指定对话生成估值。若已存在估值结果则直接返回原结果，不会重复调用 AI。

成功响应：`ValuationResultVO`。

业务错误：`对话不存在`（不存在或不属于当前用户）。

### 4.2 GET `/api/valuation/{conversationId}`

读取某条对话的估值结果。未估值时返回 `data: null`。

> 说明：此接口当前不校验对话归属，市场页可拉取任意估值结果用于展示评分。

### 4.3 POST `/api/valuation/confirm`

用户对估值结果做"接受 / 拒绝"。`accepted=true` 会把估值状态置为 `ACCEPTED`、对话置为脱敏可用。

请求体：

```json
{
  "conversationId": 1,
  "accepted": true
}
```

业务错误：

- `估值确认参数不能为空`
- `估值记录不存在`
- `对话不存在`

### 4.4 `ValuationResultVO`

```json
{
  "id": 10,
  "conversationId": 1,
  "infoDensityScore": 78,
  "logicScore": 82,
  "professionalScore": 75,
  "innovationScore": 60,
  "completenessScore": 80,
  "totalScore": 75,
  "estimatedPrice": 12.50,
  "evaluationSummary": "简短评价",
  "status": 0,
  "statusDesc": "待确认",
  "createdAt": "2026-05-22T10:00:00"
}
```

---

## 5. 数据集上架 Listing

路径前缀：`/api/listing`。`/market` 与 `/market/{id}` 公开；`/intent` 公开（买家提交意向无需登录）；其他需登录。

### 5.1 POST `/api/listing/publish`

将一条对话上架为可售数据集（必须已估值并接受、且授权出售）。重复调用相当于编辑。

请求体：

```json
{
  "conversationId": 1,
  "title": "Python 异步调试对话",
  "summary": "围绕 Python asyncio 排查的完整调试流程",
  "category": "Programming",
  "tags": "Python, Async, Debugging",
  "useCase": "Fine-tuning, eval benchmarks",
  "askPrice": 99.00
}
```

字段全部可选（`conversationId` 必填）。缺省策略：

- `title`：复用旧值 → 对话标题 → `Untitled conversation asset`
- `summary`：复用旧值 → 脱敏文本前 220 字
- `category`：复用旧值 → `${aiPlatform} Workflow` → `General`
- `tags`：复用旧值 → `${aiPlatform},Conversation`
- `useCase`：复用旧值 → `Fine-tuning, eval benchmarks, internal knowledge workflows`
- `askPrice`：> 0 才生效；缺省使用估值 `estimatedPrice`；都没有则 0

业务错误：

- `Conversation is required for publishing.`
- `Conversation not found.`
- `Please generate valuation before publishing.`
- `Please confirm the valuation before publishing.`
- `Please authorize the conversation for sale before publishing.`

成功后副作用：

- 对话状态变为 `ON_SALE` (2)
- 对话 `is_desensitized=1`

成功响应：`ListingVO`。

### 5.2 GET `/api/listing/conversation/{conversationId}`

按对话 id 查询当前用户名下的 listing。若不存在返回 `data: null`。

业务错误：`Conversation not found.`（对话不存在或不属于当前用户）。

### 5.3 GET `/api/listing/market`（公开）

所有已发布 listing，按 `published_at DESC`。返回 `ListingVO` 摘要（不含 `desensitizedContent`）。

### 5.4 GET `/api/listing/market/{id}`（公开）

某条 listing 的详情，含 `desensitizedContent`。

业务错误：`Listing not found.`（不存在或非 `PUBLISHED` 状态）。

### 5.5 POST `/api/listing/intent`（公开）

买家提交购买意向。无需登录，避免买家被登录流程劝退。后端会更新 listing 的 `intent_count` 与 `last_inquired_at`。

请求体：

```json
{
  "listingId": 1,
  "buyerName": "张三",
  "buyerEmail": "zhangsan@example.com",
  "buyerOrg": "某 AI 公司",
  "useCase": "Fine-tuning",
  "message": "希望了解更多样本"
}
```

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| listingId | long | 是 | 必须是 `PUBLISHED` 状态的 listing |
| buyerName | string | 是 | |
| buyerEmail | string | 是 | |
| buyerOrg | string | 否 | |
| useCase | string | 否 | |
| message | string | 否 | |

业务错误：

- `Listing is required.`
- `Please provide your name.`
- `Please provide your email.`
- `Listing is no longer available.`

返回 `data: null`。

### 5.6 GET `/api/listing/my`

当前用户名下所有 listing 摘要。

### 5.7 GET `/api/listing/my/intents`

当前用户名下所有 listing 收到的购买意向（按 `created_at DESC`）。

### 5.8 `ListingVO`

```json
{
  "id": 5,
  "conversationId": 1,
  "sellerUserId": 1,
  "sellerDisplayName": "Demarco",
  "title": "Python 异步调试对话",
  "summary": "...",
  "category": "Programming",
  "tags": ["Python", "Async", "Debugging"],
  "useCase": "Fine-tuning, eval benchmarks",
  "deliveryFormat": "JSONL",
  "askPrice": 99.00,
  "qualityScore": 0.78,
  "roundCount": 12,
  "intentCount": 2,
  "status": 1,
  "statusDesc": "Published",
  "publishedAt": "2026-05-22T10:00:00",
  "lastInquiredAt": "2026-05-22T11:30:00",
  "createdAt": "2026-05-22T09:50:00",
  "aiPlatform": "ChatGPT",
  "contentPreview": "脱敏后的前 160 字...",
  "desensitizedContent": "仅在详情接口返回",
  "valuation": { "...": "ValuationResultVO" }
}
```

### 5.9 `PurchaseIntentVO`

```json
{
  "id": 1,
  "listingId": 5,
  "conversationId": 1,
  "listingTitle": "Python 异步调试对话",
  "buyerName": "张三",
  "buyerEmail": "zhangsan@example.com",
  "buyerOrg": "某 AI 公司",
  "useCase": "Fine-tuning",
  "message": "希望了解更多样本",
  "status": 0,
  "statusDesc": "Pending",
  "createdAt": "2026-05-22T11:30:00"
}
```

---

## 6. 系统 System

### 6.1 GET `/`

服务标识。

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "name": "AI Data Trade Backend",
    "status": "running",
    "docs": "/api/user/test-login, /api/conversation/market, /health"
  }
}
```

### 6.2 GET `/health`

健康检查。

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "status": "UP",
    "service": "ai-data-trade-backend"
  }
}
```

---

## 7. 维护清单

新增/修改接口时，请同步本文档中以下内容：

- [ ] 路径、方法、是否需要登录（必要时更新 1.2 公开接口表）
- [ ] 请求体字段与必填说明
- [ ] 成功响应示例
- [ ] 可能的业务错误消息
- [ ] 涉及的枚举（1.5）若有新增需同步
- [ ] 涉及导出/下载/二进制响应必须显式标注 `Content-Type` 与 `Content-Disposition`
