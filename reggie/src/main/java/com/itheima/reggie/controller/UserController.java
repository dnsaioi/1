package com.itheima.reggie.controller;

import com.itheima.reggie.common.Result;
import com.itheima.reggie.common.ResultCode;
import com.itheima.reggie.dto.UserLoginDTO;
import com.itheima.reggie.entity.User;
import com.itheima.reggie.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

/**
 * 用户端认证接口：短信验证码登录 / 退出。
 * 前端页面在 resources/front，调用 /user/sendMsg、/user/login、/user/loginout。
 *
 * TASK 01：统一响应 Result。
 */
@Slf4j
@RestController
@RequestMapping("/user")
public class UserController {

    @Autowired
    private UserService userService;

    /** 发送验证码：响应里不含验证码，去控制台看 */
    @PostMapping("/sendMsg")
    public Result<String> sendMsg(@RequestBody UserLoginDTO dto) {
        if (dto.getPhone() == null || dto.getPhone().trim().isEmpty()) {
            return Result.error(ResultCode.PARAM_ERROR, "手机号不能为空");
        }
        userService.sendCode(dto.getPhone());
        return Result.success("验证码已发送，请查看控制台输出的验证码");
    }

    /** 登录 / 注册：验证码通过后把用户 id 存入 Session */
    @PostMapping("/login")
    public Result<User> login(HttpServletRequest request, @RequestBody UserLoginDTO dto) {
        if (dto.getPhone() == null || dto.getPhone().trim().isEmpty()
                || dto.getCode() == null || dto.getCode().trim().isEmpty()) {
            return Result.error(ResultCode.PARAM_ERROR, "手机号和验证码不能为空");
        }

        User user;
        try {
            user = userService.login(dto.getPhone(), dto.getCode());
        } catch (RuntimeException ex) {
            // 验证码错误/过期统一按凭证错误 4001 返回
            return Result.error(ResultCode.CREDENTIAL_ERROR, ex.getMessage());
        }

        if (user.getStatus() != null && user.getStatus() == 0) {
            return Result.error(ResultCode.ACCOUNT_DISABLED);
        }

        request.getSession().setAttribute("user", user.getId());
        return Result.success(user);
    }

    /** 退出登录：清除 Session 中的 user */
    @PostMapping("/loginout")
    public Result<String> loginout(HttpServletRequest request) {
        request.getSession().removeAttribute("user");
        return Result.success("退出成功");
    }
}
