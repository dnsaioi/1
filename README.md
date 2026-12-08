# 1

本仓库包含两个 Spring Boot 项目：

## 1. reggie/ —— 瑞吉外卖注册登录（TASK 01 统一响应改造）

- 员工端 + 用户端注册登录，手机验证码登录
- 登录接口统一响应：`Result` / `ResultCode`，空用户名 `400`、错误密码 `4001`、成功 `200`
- 全局异常处理 `GlobalExceptionHandler`，失败 5 分钟 5 次锁定
- 运行：IDEA 打开 `reggie/` 目录，启动 `com.itheima.reggie.ReggieApplication`
- 页面：`http://localhost:8080/backend/page/login/login.html`、`http://localhost:8080/front/page/login.html`

## 2. 注册登录教学源码/ —— 注册登录教学源码

原始教学源码（JWT + BCrypt 版本），保留供对照。
