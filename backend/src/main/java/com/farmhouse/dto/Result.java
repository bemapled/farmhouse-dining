package com.farmhouse.dto;

import lombok.Data;

/**
 * 统一API响应封装类
 * <p>
 * 用于统一所有Controller接口的返回格式，包含状态码、消息和响应数据。
 * 通过静态工厂方法简化前端对接，所有API接口都应使用此类进行包装返回。
 */
@Data
public class Result {

    /**
     * 响应状态码，遵循HTTP状态码规范
     * 例如：200 表示成功，400 表示客户端错误，500 表示服务端错误
     */
    private Integer code;

    /**
     * 响应消息，用于描述响应结果
     * 成功时通常为 "操作成功"，失败时为具体的错误描述
     */
    private String message;

    /**
     * 响应数据，可以是任意类型的Java对象
     * 成功时携带具体的业务数据，失败时为 null
     */
    private Object data;

    /**
     * 私有构造方法，强制通过静态工厂方法创建实例
     * 确保响应对象的创建方式统一且语义明确
     */
    private Result() {
    }

    /**
     * 成功响应（无自定义消息，带数据）
     * <p>
     * 最常用的成功响应方法，消息默认为"操作成功"。
     *
     * @param data 返回给前端的业务数据，可为 null
     * @return 封装好的成功响应对象
     */
    public static Result ok(Object data) {
        Result result = new Result();
        result.setCode(200);
        result.setMessage("操作成功");
        result.setData(data);
        return result;
    }

    /**
     * 成功响应（自定义消息，带数据）
     * <p>
     * 当需要在成功时返回特定的提示消息时使用此方法。
     *
     * @param msg  自定义的成功提示消息
     * @param data 返回给前端的业务数据，可为 null
     * @return 封装好的成功响应对象
     */
    public static Result ok(String msg, Object data) {
        Result result = new Result();
        result.setCode(200);
        result.setMessage(msg);
        result.setData(data);
        return result;
    }

    /**
     * 失败响应
     * <p>
     * 当业务逻辑出现异常或验证失败时使用此方法返回错误信息。
     * code 参数允许自定义业务错误码，便于前端根据不同的错误码做不同处理。
     *
     * @param code 自定义的错误状态码，用于区分不同的错误类型
     * @param msg  错误描述消息，说明失败原因
     * @return 封装好的失败响应对象，data 字段为 null
     */
    public static Result fail(Integer code, String msg) {
        Result result = new Result();
        result.setCode(code);
        result.setMessage(msg);
        result.setData(null);
        return result;
    }
}
