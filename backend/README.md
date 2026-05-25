# Backend

Spring Boot 后端服务，负责用户登录、对话上传、估值、脱敏展示、JSONL 导出和市场接口。

## 推荐打开方式

- 用 IDEA **只打开** [backend](./) 目录
- 不建议在 Java 开发阶段直接把整个仓库当成单一 IDEA 工程打开

## 技术栈

- Java 17
- Spring Boot 3.2.x
- MyBatis-Plus
- MySQL 8
- JWT

## 配置文件约定

- [application.yml](./src/main/resources/application.yml)：公共基础配置，默认 profile 为 `dev`
- [application-dev.yml](./src/main/resources/application-dev.yml)：本地开发配置
- [application-prod.yml](./src/main/resources/application-prod.yml)：生产环境配置模板
- [application-local.yml.example](./src/main/resources/application-local.yml.example)：可选的本机覆盖示例

### 常用 profile

- `dev`：本地开发，默认启用，允许 `mock-mode=true`
- `prod`：生产环境，依赖环境变量注入数据库、JWT、微信和 AI 配置
- `dev,local`：本地开发 + 个人机器覆盖配置

## 本地启动

### 方式一：IDEA

1. 以 Maven 项目导入 [backend/pom.xml](./pom.xml)
2. 等待依赖同步完成
3. 右键运行 [AiDataTradeApplication.java](./src/main/java/com/aidata/AiDataTradeApplication.java)

### 方式二：命令行

```powershell
mvn spring-boot:run
```

如果要显式指定 profile：

```powershell
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

如果你新增了 `application-local.yml`，可以这样启动：

```powershell
mvn spring-boot:run -Dspring-boot.run.profiles=dev,local
```

## 数据库初始化

先执行 [../sql/init.sql](../sql/init.sql)。

应用启动时还会自动检查并补齐 `conversation` 表里和导出授权相关的字段：

- `authorized_for_sale`
- `authorized_at`
- `last_exported_at`

默认本地配置：

- 数据库：`aidatatrade`
- 用户名：`root`
- 密码：`root`

## 常用环境变量

### 开发环境

- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`
- `JWT_SECRET`
- `AI_VALUATION_API_KEY`
- `WX_APP_ID`
- `WX_APP_SECRET`

### 生产环境

生产环境至少要提供：

- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`
- `JWT_SECRET`
- `AI_VALUATION_API_KEY`
- `WX_APP_ID`
- `WX_APP_SECRET`

## 常见问题

### IDEA 找不到主类

- 只打开 [backend](./) 目录
- 确认 Maven 已接管
- 重新加载 Maven 项目后再运行主类

### 配置注入失败

- 确认 `src/main/resources` 被 IDEA 识别为 Resources Root
- 确认当前激活的 profile 正确
- 确认 `jwt.secret`、数据库配置、微信配置存在

### Lombok 爆红

- 安装 Lombok 插件
- 开启 Annotation Processing
