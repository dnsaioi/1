package com.itheima.reggie.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.itheima.reggie.entity.User;

/**
 * 用户端业务：发送验证码、手机号登录/注册。
 */
public interface UserService extends IService<User> {

    /** 发送验证码：随机 6 位，打印到控制台，不返回给前端 */
    void sendCode(String phone);

    /** 校验验证码并按手机号查人，查不到就自动注册 */
    User login(String phone, String code);
}
