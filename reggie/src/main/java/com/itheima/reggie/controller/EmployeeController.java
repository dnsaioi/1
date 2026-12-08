package com.itheima.reggie.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.itheima.reggie.common.Result;
import com.itheima.reggie.common.ResultCode;
import com.itheima.reggie.entity.Employee;
import com.itheima.reggie.service.EmployeeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.DigestUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 员工控制器（PPT 第41页 文件10-6、第49页 logout）
 * 登录：MD5 加密密码 + Session 存员工 id；退出：清除 Session 中的 employee。
 *
 * TASK 01：登录接口改造为统一响应 Result：
 *   空用户名      -> 400
 *   密码/账号错误 -> 4001
 *   登录成功      -> 200
 */
@Slf4j
@RestController
@RequestMapping("/employee")
public class EmployeeController {

    /** 练习 2：同一账号 5 分钟内最多失败 5 次，超过就锁定 */
    private static final int MAX_FAIL_TIMES = 5;
    private static final long LOCK_WINDOW_MS = 5 * 60 * 1000L;

    /** 登录失败记录：账号 → (失败次数, 第一次失败的时间) */
    private final ConcurrentHashMap<String, FailRecord> failRecords = new ConcurrentHashMap<>();

    /** 一条失败记录（Java 11 不能用 record，用静态内部类） */
    private static class FailRecord {
        final int count;
        final long firstFailAt;

        FailRecord(int count, long firstFailAt) {
            this.count = count;
            this.firstFailAt = firstFailAt;
        }
    }

    @Autowired
    private EmployeeService employeeService;

    /**
     * 员工登录（PPT 第34～43页）
     * TASK 01：统一响应 Result；练习 2：增加登录失败次数限制。
     */
    @PostMapping("/login")
    public Result<Employee> login(HttpServletRequest request, @RequestBody Employee employee) {
        String username = employee.getUsername() == null ? "" : employee.getUsername().trim();

        // TASK 01 规则①：用户名为空 -> 400
        if (username.isEmpty()) {
            return Result.error(ResultCode.PARAM_ERROR, "用户名不能为空");
        }

        //⓪ 先看这个账号是不是已经被锁定（练习 2）
        FailRecord record = failRecords.get(username);
        if (record != null) {
            long elapsed = System.currentTimeMillis() - record.firstFailAt;
            if (elapsed >= LOCK_WINDOW_MS) {
                //5 分钟窗口过去，自动解锁并重新开始计数
                failRecords.remove(username);
            } else if (record.count >= MAX_FAIL_TIMES) {
                long remainSeconds = (LOCK_WINDOW_MS - elapsed + 999) / 1000;
                return Result.error(ResultCode.ACCOUNT_LOCKED,
                        "账号已锁定，请 " + remainSeconds + " 秒后再试");
            }
        }

        //1. 将页面提交的密码 password 进行 MD5 加密处理
        String password = employee.getPassword();
        if (password == null) {
            // TASK 01 规则②：密码为空也按凭证错误处理 -> 4001
            recordFail(username);
            return Result.error(ResultCode.CREDENTIAL_ERROR);
        }
        password = DigestUtils.md5DigestAsHex(password.getBytes());

        //2. 根据页面提交的用户名 username 查询数据库
        LambdaQueryWrapper<Employee> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Employee::getUsername, username);
        Employee emp = employeeService.getOne(queryWrapper);

        //3. 账号或密码错误 -> 4001，并记一次失败（练习 2）
        if (emp == null || !emp.getPassword().equals(password)) {
            recordFail(username);
            return Result.error(ResultCode.CREDENTIAL_ERROR);
        }

        //4. 查看员工状态，如果为已禁用状态，则返回员工已禁用结果（管理员主动禁用不计数）
        if (emp.getStatus() == 0) {
            return Result.error(ResultCode.ACCOUNT_DISABLED);
        }

        //5. 登录成功，清零失败次数（练习 2）
        failRecords.remove(username);

        //6. 将员工Id存入Session并返回员工信息（成功 -> 200）
        request.getSession().setAttribute("employee", emp.getId());
        return Result.success(emp);
    }

    /**
     * 记一次登录失败（练习 2）
     * 用 compute 保证「读-改-写」原子，并发失败不会丢计数；超过 5 分钟重新开窗口。
     */
    private void recordFail(String username) {
        long now = System.currentTimeMillis();
        failRecords.compute(username, (key, old) -> {
            if (old == null || now - old.firstFailAt >= LOCK_WINDOW_MS) {
                return new FailRecord(1, now);
            }
            return new FailRecord(old.count + 1, old.firstFailAt);
        });
    }

    /**
     * 员工退出（PPT 第47～50页）
     */
    @PostMapping("/logout")
    public Result<String> logout(HttpServletRequest request) {
        //清除Session中保存的当前登录员工的id
        request.getSession().removeAttribute("employee");
        return Result.success("退出成功");
    }
}
