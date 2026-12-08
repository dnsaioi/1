package com.itheima.reggie.common;

/**
 * 自定义业务异常类
 * 增加 code 字段，供全局异常处理器统一包装成 Result 返回。
 */
public class CustomException extends RuntimeException {

    private final ResultCode resultCode;

    /** 默认业务错误码 */
    public CustomException(String message) {
        this(ResultCode.SERVER_ERROR, message);
    }

    /** 指定枚举状态码 */
    public CustomException(ResultCode resultCode) {
        super(resultCode.getMsg());
        this.resultCode = resultCode;
    }

    /** 指定枚举状态码 + 自定义消息 */
    public CustomException(ResultCode resultCode, String message) {
        super(message);
        this.resultCode = resultCode;
    }

    public ResultCode getResultCode() {
        return resultCode;
    }
}
