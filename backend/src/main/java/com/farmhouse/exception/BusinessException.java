/*
 * ============================================================
 * BusinessException.java — 业务异常类
 * ============================================================
 * 功能说明：
 *   1. 封装业务逻辑中的异常情况（如库存不足、状态不允许操作等）
 *   2. 被 GlobalExceptionHandler 统一捕获并返回 409 状态码
 * ============================================================
 */

package com.farmhouse.exception;

/**
 * 业务异常
 * 用于在 Service 层抛出可预期的业务错误，由全局异常处理器统一转换为 HTTP 409 响应
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }

    public BusinessException(String message, Throwable cause) {
        super(message, cause);
    }
}
