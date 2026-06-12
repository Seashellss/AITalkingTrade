# Miniprogram

微信小程序前端工程。

## 推荐打开方式

- 使用微信开发者工具打开 [miniprogram](./) 目录
- 不建议在 IDEA 中把小程序和后端一起当 Java 工程处理

## 目录说明

- [app.js](./app.js)：小程序入口
- [config/index.js](./config/index.js)：小程序环境配置
- [utils/request.js](./utils/request.js)：请求封装
- [pages/index](./pages/index)：市场页
- [pages/upload](./pages/upload)：上传页
- [pages/my-uploads](./pages/my-uploads)：我的上传
- [pages/detail](./pages/detail)：对话详情
- [pages/valuation](./pages/valuation)：估值结果
- [pages/profile](./pages/profile)：个人中心

## 环境配置

API 地址已经从 `app.js` 抽离到 [config/index.js](./config/index.js)。

当前默认配置：

- `dev`：`http://127.0.0.1:8080`
- `prod`：`https://your-production-api.example.com`

如果你要切环境，只需要修改：

- `currentEnv`
- 或者对应环境下的 `baseUrl`

## 开发流程

1. 先启动后端服务
2. 在微信开发者工具中打开 [miniprogram](./)
3. 确认 [config/index.js](./config/index.js) 里的 `baseUrl` 指向后端
4. 编译并预览页面

## 登录说明

- 开发阶段可使用“测试登录”
- 真机或真实环境可使用微信登录接口

## 依赖接口

接口总览见 [../docs/API.md](../docs/API.md)。
