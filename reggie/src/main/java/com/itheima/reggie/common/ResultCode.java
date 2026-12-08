package com.itheima.reggie.common;

/**
 * TASK 01 统一响应状态码枚举（resultCode 枚举）
 *
 * 课堂要求：
 *   正确账号 -> 200
 *   错误密码 -> 4001
 *   空用户名 -> 400
 * 其余为配套的业务状态码。
 */
public enum ResultCode {

    SUCCESS(200, "成功"),

    /* 400 参数错误：空用户名 */
    PARAM_ERROR(400, "请求参数错误"),

    /* 4001 凭证错误：密码错误 / 验证码错误 */
    CREDENTIAL_ERROR(4001, "用户名或密码错误"),

    /* 其他业务状态 */
    ACCOUNT_DISABLED(4030, "账号已禁用"),
    ACCOUNT_LOCKED(4031, "账号已锁定"),
    NOT_LOGIN(4010, "未登录"),
    SERVER_ERROR(5000, "服务器内部错误");

    private final Integer code;
    private final String msg;

    ResultCode(Integer code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    public Integer getCode() {
        return code;
    }

    public String getMsg() {
        return msg;
    }
}
