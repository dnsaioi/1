# 瑞吉外卖 — PPT 第 26～50 页实现 + 两条登录安全练习

本项目严格按《第10章 Spring Boot综合项目实战——瑞吉外卖》PPT 第 26～50 页的操作指示实现，并在此基础上完成两条练习：用户端随机验证码登录、员工端登录失败锁定。

- 第 26 页：IDEA 创建 Maven 项目 `reggie`，配置 `pom.xml`（文件10-1）
- 第 27 页：编写 `application.yml`（文件10-2）
- 第 28 页：导入前端资源，资源下同时包含**员工端 `backend/`** 和**用户端 `front/`** 两套界面
- 第 29 页：导入后端基础文件（通用类、配置类、实体类、工具类）
- 第 30 页：Lombok 配置
- 第 31～50 页：管理端登录管理（员工登录、员工退出），采用 PPT 规定的 **MD5 加密 + Session 保存登录状态**
- 练习 1：`/user/sendMsg` 随机生成 6 位验证码，打印到 IDEA 控制台代替短信，不返回给前端；`/user/login` 校验后作废
- 练习 2：员工登录同一账号 5 分钟内失败 5 次锁定，成功登录后清零，超时自动解锁
- **TASK 01（课堂）：登录接口改造成统一响应版本** —— 新增 `Result` 类 + `ResultCode` 枚举 + 全局异常处理器，登录接口统一返回 `Result`（正确账号 200、错误密码 4001、空用户名 400），保留原有 MD5+Session 与失败锁定逻辑

## 一、目录结构

```text
reggie/
├── pom.xml                         # 文件10-1 教材依赖（仅保留 PPT 列出的依赖）
├── api.http                        # 登录/退出接口测试
├── sql/db_reggie.sql               # 第24页建库建表脚本（11 张表，admin 密码为 PPT 原版 MD5）
└── src/main/
    ├── java/com/itheima/reggie/
    │   ├── ReggieApplication.java  # 启动类，带 @ServletComponentScan（第46页）
    │   ├── common/                 # CustomException / GlobalExceptionHandler / JacksonObjectMapper / R
    │   ├── config/WebMvcConfig.java# 静态资源映射（/backend/**、/front/**）+ JSON 转换器
    │   ├── controller/EmployeeController.java  # 文件10-6 + 第49页 logout + 练习2失败锁定
    │   ├── controller/UserController.java      # 练习1：用户端发验证码/登录/退出
    │   ├── dto/UserLoginDTO.java               # 用户端登录参数
    │   ├── entity/                 # 11 个实体类（Lombok 注解）
    │   ├── filter/LoginCheckFilter.java        # 文件10-7，另放行 /user/** 认证接口
    │   ├── mapper/EmployeeMapper.java          # 文件10-3
    │   ├── mapper/UserMapper.java              # 用户端查询
    │   ├── service/EmployeeService.java        # 文件10-4
    │   ├── service/UserService.java            # 用户端业务接口
    │   ├── service/impl/EmployeeServiceImpl.java # 文件10-5
    │   ├── service/impl/UserServiceImpl.java   # 练习1：随机验证码逻辑
    │   └── utils/ValidateCodeUtils.java
    └── resources/
        ├── application.yml         # 文件10-2
        ├── backend/                # 员工端界面（管理端）
        └── front/                  # 用户端界面
```

`resources` 下只有一套 `backend/` 和一套 `front/`，与 PPT 第 28 页截图一致；已删除多余的 `front/front/` 重复目录。

## 二、数据库

本机是免安装版 MySQL 8.0.29，位置 `E:\mysql`，root 密码 `123456`。

1. 双击 `E:\mysql\启动MySQL.bat` 启动（停止用 `停止MySQL.bat`）。
2. 已导入 `db_reggie`；如需重建：

```bash
"E:\mysql\bin\mysql.exe" -uroot -p123456 < sql/db_reggie.sql
```

`application.yml` 中数据源密码已按本机改为 `123456`。脚本创建 11 张表，`admin` 初始密码 `123456`，数据库中存的是 PPT 原版 MD5 值 `e10adc3949ba59abbe56e057f20f883e`。

## 三、IDEA 运行

1. `File` → `Open` 打开 `D:\work巴蒂\2026-11-24-10-23-36\reggie`。
2. Project SDK 可用 JDK 11 / 17 / 22。IDEA 当前是 JDK 22，因此 `pom.xml` 中 Lombok 使用 **1.18.38**（PPT 原为 1.18.20，旧版不兼容 JDK 22；这是唯一一处兼容性调整）。`java.version` 写为 `11`（PPT 原文 `1.11` 不被 javac 9+ 接受）。
3. Maven 用 IDEA 自带版本：`E:\java\IntelliJ IDEA 2026.1.1\plugins\maven\lib\maven3`。本机独立 Maven 3.6.3 的 `settings.xml` 格式损坏，勿用。
4. 勾选 `Settings` → `Build, Execution, Deployment` → `Compiler` → `Annotation Processors` → `Enable annotation processing`。
5. 若改过 `pom.xml`，右键 `pom.xml` → `Maven` → `Reload Project`，再 `Build` → `Rebuild Project`。
6. 运行 `com.itheima.reggie.ReggieApplication`。

## 四、两套界面入口

- 员工端登录：<http://localhost:8080/backend/page/login/login.html>
- 用户端登录：<http://localhost:8080/front/page/login.html>

两者都由 `WebMvcConfig` 的 `/backend/**`、`/front/**` 静态资源映射提供，且被 `LoginCheckFilter` 直接放行，无需先登录即可打开。

## 五、登录管理实现（PPT 第 32～50 页）

严格按 PPT 文件10-3～10-7 实现：

- `EmployeeMapper extends BaseMapper<Employee>`（第38页）
- `EmployeeService extends IService<Employee>`（第39页）
- `EmployeeServiceImpl extends ServiceImpl<EmployeeMapper, Employee>`（第40页）
- `EmployeeController.login()`：MD5 加密密码 → 按 username 查询 → 校验密码 → 校验 status → Session 存 `employee` → `R.success(emp)`（第37、41页）
- `LoginCheckFilter`：放行 `/employee/login`、`/employee/logout`、`/backend/**`、`/front/**`；未登录返回 `NOTLOGIN`（第44～46页）
- `EmployeeController.logout()`：清除 Session 中的 `employee`（第47～50页）

前端 `backend/page/login/login.html` 的 `handleLogin()` 在 `code=1` 时把返回数据存入 `localStorage.userInfo` 并跳转 `/backend/index.html`；`backend/index.html` 的 `logout()` 在 `code=1` 时清除 `localStorage.userInfo` 并返回登录页。

## 六、两条登录安全练习

### 练习 1：用户端验证码随机化

- `UserServiceImpl.sendCode()` 用 `String.format("%06d", new Random().nextInt(1000000))` 生成 6 位随机码，按手机号在内存暂存 5 分钟，并通过日志打印到 IDEA 控制台：`【演示短信】手机号 ... 的验证码是：xxxxxx`。同时写入项目根目录 `verification-code.txt`，直接打开这个文件也能看到验证码（不通过接口返回，仍符合练习要求）。
- `UserController.sendMsg()` 的响应**不包含验证码**，只提示“验证码已发送，请查看控制台输出的验证码”。
- `login()` 校验通过后立刻作废验证码，防止重放；手机号格式不合法直接报错。
- 前端 `front/page/login.html` 的 `getCode()` 不再自己生成验证码，调用 `/user/sendMsg`；登录仍调用 `/user/login`。

### 练习 2：员工登录失败次数限制

- `EmployeeController` 用 `ConcurrentHashMap<账号, FailRecord>` 记录「失败次数 + 首次失败时间」，`compute` 保证并发安全。
- 账号不存在或密码错误计一次失败；5 分钟内满 5 次后，第 6 次起即使密码正确也返回 `账号已锁定，请 N 秒后再试`。
- 登录成功清零失败次数；超过 5 分钟窗口自动解锁；账号被管理员禁用不计入失败次数。

## 七、接口测试

`api.http` 可直接测试：

```text
POST /employee/login {"username":"admin","password":"123456"}
=> code=1，data 为 Employee 对象

POST /employee/login {"username":"admin","password":"wrong"}
=> code=0，msg=用户名或密码错误！

POST /employee/logout
=> code=1，data=退出成功

POST /user/sendMsg {"phone":"13800001111"}
=> code=1，响应不含验证码；验证码打印在 IDEA 控制台

POST /user/login {"phone":"13800001111","code":"控制台验证码"}
=> code=1，data 为 User 对象；同一验证码再次登录 => code=0，验证码已过期，请重新发送

员工端连续 5 次错误密码后，第 6 次正确密码
=> code=0，msg=账号已锁定，请 N 秒后再试
```

## 七·补、TASK 01 统一响应改造（课堂任务）

新增/改造文件：

| 文件 | 说明 |
| --- | --- |
| `common/ResultCode.java`（新增） | 状态码枚举：`SUCCESS(200)`、`PARAM_ERROR(400)`、`CREDENTIAL_ERROR(4001)`、`ACCOUNT_DISABLED(4030)`、`ACCOUNT_LOCKED(4031)` 等 |
| `common/Result.java`（新增） | 统一响应类 `Result<T>`，字段 `code/msg/data`，`success()`/`error()` 静态方法，code 取自枚举 |
| `common/CustomException.java`（改造） | 增加 `ResultCode` 字段，异常可携带状态码；保留旧单参构造 |
| `common/GlobalExceptionHandler.java`（改造） | 捕获异常统一包装成 `Result`，code 与 msg 来自异常枚举 |
| `controller/EmployeeController.java`（改造） | 登录/退出返回 `Result`：空用户名 400、账号或密码错误 4001、成功 200；失败锁定改用 `ACCOUNT_LOCKED(4031)` |
| `controller/UserController.java`（改造） | 用户端登录/发验证码/退出返回 `Result`：参数空 400、验证码错误 4001、成功 200 |
| `service/impl/UserServiceImpl.java`（改造） | 抛出的业务异常带上枚举 code，供全局处理器统一包装 |
| 前端两个 `login.html`（改造） | 成功判断同时兼容 `code=200` 与旧 `code=1`，页面照常跳转 |

三条规则实测（`api.http` 第 1 / 2 / 2b 条）：

```text
POST /employee/login {"username":"admin","password":"123456"} => code=200
POST /employee/login {"username":"admin","password":"wrong"}   => code=4001
POST /employee/login {"username":"","password":"123456"}       => code=400
```

**提交说明（push 时 commit message 建议）**：
`refactor(login): 登录接口改造为统一响应 Result，新增 Result/ResultCode 与全局异常处理，空用户名400/错误密码4001/成功200`

## 七·补2、图片补充 TASK 01：按编号查账号（2026-12-10）

投屏图片要求：后台要能按 id 查一个账号，前端地址 `/admin/employee/3`，两段代码共 5 处填空，补上并跑通；
id 查不到时返回 `code=200, data=null`，不能 500。

5 处填空对应实现：

| 空 | 代码 | 落点 |
| --- | --- | --- |
| ① | `@RestController` | `controller/AdminEmployeeController.java` |
| ② | `@GetMapping("/employee/{id}")` | 同上，类上已有 `@RequestMapping("/admin")` |
| ③ | `@PathVariable("id") Long id` | `getById` 方法参数（显式写名字，避免无参数名信息时 500） |
| ④ | `employeeService.getById(id)` | `return Result.success(...)` |
| ⑤ | `#{id}` | `resources/mapper/EmployeeMapper.xml` 的 `where id = #{id}` |

配套改动：
- `EmployeeMapper.java` 显式声明 `Employee getById(Long id)`（图片提示「Mapper 接口已有 getById」）。
- `EmployeeService.java` / `EmployeeServiceImpl.java` 增加同名方法，委托 `baseMapper.getById(id)`，
  确保走 XML SQL 而不是 MyBatis-Plus 默认 `selectById`。
- `application.yml` 增加 `mybatis-plus.mapper-locations: classpath:mapper/*.xml`。
- `api.http` 增加第 9、10 条测试：`/admin/employee/3` 与 `/admin/employee/9999`。

说明：项目原有 `EmployeeController` 使用 `@RequestMapping("/employee")` 承载登录/退出，
为了不破坏原有接口，图片里的 `/admin` 控制器单独放在 `AdminEmployeeController.java`。
访问该接口前需先登录员工端（Session 中有 employee），否则登录过滤器返回 NOTLOGIN。

实测验证（已启动服务 + MySQL）：
- `GET /admin/employee/3` → `{"code":200,"msg":"成功","data":{"id":"3","username":"wanggu","name":"王股",...}}`
- `GET /admin/employee/9999` → `{"code":200,"msg":"成功","data":null}`，不是 500
- 为贴合投屏示例，已在 `db_reggie.employee` 插入 id=3 / username=wanggu 的演示账号（密码 123456 的 MD5）。
- `GlobalExceptionHandler` 增加兜底 `Exception` 处理，任何未预期异常也统一返回 `Result`（5000），不再裸 500。

## 八、已实际验证（JDK 22 + MySQL 8.0.29）

- `BUILD SUCCESS`，28 个 Java 源文件编译通过。
- 员工端页面 `/backend/page/login/login.html` → HTTP 200。
- 用户端页面 `/front/page/login.html` → HTTP 200。
- `admin/123456` 登录 → `code=1`，`data` 为教材版 `Employee` 对象（MD5 密码），Session 写入 `employee`。
- 错误密码 → `code=0`，`msg=用户名或密码错误！`。
- 未登录访问受保护接口 → `code=0`，`msg=NOTLOGIN`。
- 退出 → `code=1`，`data=退出成功`；退出后同一 Session 再访问受保护接口仍返回 `NOTLOGIN`。
- 练习 1：发验证码响应无 `code`，控制台打印 `110285`；错误码 → `验证码不正确`；正确码 → `code=1` 并自动注册用户；重放 → `验证码已过期，请重新发送`。
- 练习 2：`admin` 连续 5 次错密码后第 6 次正确密码 → `账号已锁定，请 300 秒后再试`；换其他账号不受影响；先错 3 次再成功登录后，再错 4 次仍能正确登录，证明成功已清零。

## 九、TASK 03：列表按条件筛，也能全查（本次课堂作业）

图片里两处 Controller 填空、三处 XML 填空已经填好并放进项目：

**Controller（`EmployeeListController.java`）**

```java
@GetMapping("/employees")
public Result<List<Employee>> list(
        @RequestParam(required = false) String name,
        @RequestParam(required = false) Integer status) {
    return Result.success(employeeService.list(name, status));
}
```

**XML（`EmployeeMapper.xml`）三处填空依次是**

```xml
<where>
<if test="name != null and name != ''">
</where>
```

完整 SQL：

```xml
<select id="list" resultType="com.itheima.reggie.entity.Employee">
    select * from employee
    <where>
        <if test="name != null and name != ''">
            and name like concat('%', #{name}, '%')
        </if>
        <if test="status != null">
            and status = #{status}
        </if>
    </where>
    order by id
</select>
```

四种组合（先执行 `api.http` 第 1 条登录，保持 Session）：

```text
GET /employees                      -> 全部员工（实测 2 条：admin / wanggu）
GET /employees?name=管理             -> 姓名包含“管理”，实测命中“管理员”
GET /employees?status=1             -> 状态为 1，实测 2 条
GET /employees?name=王股&status=1    -> 两个条件同时生效，实测命中“王股”
```

链路文件：`EmployeeListController.java` → `EmployeeService.list()` → `EmployeeServiceImpl.list()` → `EmployeeMapper.list()` → `EmployeeMapper.xml` 的 `<select id="list">`。
