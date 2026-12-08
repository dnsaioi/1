package com.itheima.reggie.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 用户端登录参数：手机号 + 验证码
 * 前端 /user/login、/user/sendMsg 都提交这两个字段。
 */
@Data
public class UserLoginDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String phone;

    private String code;
}
