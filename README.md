# AI Data Trade

AI Data Trade 是一个面向 AI 对话数据资产化的项目仓库，当前以“前后端分离 + 单仓库”的方式组织，重点开发方向是后端能力和用户 Web 端。

## 仓库结构

```text
ai-data-trade/
├─ backend/        Spring Boot 后端
├─ miniprogram/    微信小程序
├─ web/            用户端 Web
├─ docs/           项目文档
├─ sql/            数据库初始化脚本
└─ pom.xml         根目录聚合 pom
```

## 推荐打开方式

- 后端：IDEA 打开 [backend](./backend) 或 [backend/pom.xml](./backend/pom.xml)
- 小程序：微信开发者工具打开 [miniprogram](./miniprogram)
- Web：VSCode 打开仓库根目录，在终端运行 `node web/server.js`

## 启动顺序

1. 执行 [sql/init.sql](./sql/init.sql) 初始化 MySQL
2. 启动 [backend](./backend) 中的 Spring Boot 服务
3. 打开 [miniprogram](./miniprogram) 或运行 [web](./web)

## 文档入口

- 项目开发计划：[docs/PROJECT_PLAN.md](./docs/PROJECT_PLAN.md)
- 技术规范：[docs/TECH_SPEC.md](./docs/TECH_SPEC.md)
- API 文档：[docs/API.md](./docs/API.md)
- 后端说明：[backend/README.md](./backend/README.md)
- 小程序说明：[miniprogram/README.md](./miniprogram/README.md)
- Web 说明：[web/README.md](./web/README.md)

## 当前重点

- 完善用户登录、上传、估值、授权出售、JSONL 导出主链路
- 建立清晰的项目开发计划和技术规范
- 统一数据库命名规范，所有业务表调整为 `t_xxx` 前缀
- 为后续管理后台、数据集上架和交易闭环做准备
