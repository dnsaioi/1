package com.itheima.reggie.common;

import lombok.Data;

/**
 * TASK 01 统一响应类（Result）
 * 登录接口改造后统一返回本对象：code / msg / data。
 * 状态码取自 {@link ResultCode} 枚举，不在使用旧的 code=1/0。
 *
 * @param <T> 业务数据类型
 */
@Data
public class Result<T> {

    private Integer code;
    private String msg;
    private T data;

    private Result() {
    }

    /** 成功，使用 200 */
    public static <T> Result<T> success(T data) {
        Result<T> result = new Result<>();
        result.setCode(ResultCode.SUCCESS.getCode());
        result.setMsg(ResultCode.SUCCESS.getMsg());
        result.setData(data);
        return result;
    }

    public static <T> Result<T> success() {
        return success(null);
    }

    /** 失败，状态码来自枚举 */
    public static <T> Result<T> error(ResultCode resultCode) {
        Result<T> result = new Result<>();
        result.setCode(resultCode.getCode());
        result.setMsg(resultCode.getMsg());
        return result;
    }

    /** 失败，状态码来自枚举，但用自定义消息覆盖（如锁定剩余秒数） */
    public static <T> Result<T> error(ResultCode resultCode, String msg) {
        Result<T> result = error(resultCode);
        result.setMsg(msg);
        return result;
    }
}
