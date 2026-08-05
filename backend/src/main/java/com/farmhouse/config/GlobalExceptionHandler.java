package com.farmhouse.config;

import com.farmhouse.dto.Result;
import com.farmhouse.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理器
 * <p>
 * 统一拦截所有 Controller 层抛出的异常，将异常信息包装为统一的 Result 响应格式，
 * 避免异常堆栈直接暴露给前端，提升系统的健壮性和用户体验。
 * 使用 @RestControllerAdvice 实现对所有 @RestController 的统一异常拦截。
 * <p>
 * 异常处理优先级（Spring 按最具体匹配选择 handler）：
 * 1. MethodArgumentNotValidException → 400 参数校验失败
 * 2. DuplicateKeyException → 409 数据唯一键冲突
 * 3. RuntimeException（包含 BusinessException 等业务异常）→ 409 业务错误
 * 4. Exception（兜底）→ 500 服务器内部错误
 *
 * @author 小A
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理参数校验失败异常
     * <p>
     * 当使用 @Valid 或 @Validated 注解校验的请求参数不符合约束时，
     * Spring 会抛出 MethodArgumentNotValidException。
     * 本方法提取第一条字段校验错误信息作为响应消息返回给前端。
     *
     * @param ex 参数校验异常，包含所有字段的校验失败信息
     * @return Result — code=400，message=第一条校验失败的中文提示信息
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result handleValidationException(MethodArgumentNotValidException ex) {
        // 获取第一个字段校验失败的错误信息（优先级按字段在 DTO 中的声明顺序）
        String errorMessage = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .findFirst()
                .map(fieldError -> fieldError.getDefaultMessage())
                .orElse("参数校验失败");
        log.warn("参数校验失败：{}", errorMessage);
        return Result.fail(400, errorMessage);
    }

    /**
     * 处理数据库唯一键冲突异常
     * <p>
     * 当插入或更新数据时违反数据库唯一约束（如手机号重复、分类名称重复等），
     * Spring 的 DataAccessException 体系会将底层 JDBC 异常包装为 DuplicateKeyException。
     *
     * @param ex 唯一键冲突异常，包含具体的约束冲突信息
     * @return Result — code=409，message="数据已存在"
     */
    @ExceptionHandler(DuplicateKeyException.class)
    public Result handleDuplicateKeyException(DuplicateKeyException ex) {
        log.warn("数据唯一键冲突：{}", ex.getMessage());
        return Result.fail(409, "数据已存在");
    }

    /**
     * 处理业务异常
     * <p>
     * 业务层抛出的可预期错误（如菜品上架时不可删除、订单状态不允许操作等），
     * 返回 409 并将业务提示信息直接透传给前端。
     *
     * @param ex 业务异常，包含面向用户的错误描述信息
     * @return Result — code=409，message=业务错误描述
     */
    @ExceptionHandler(BusinessException.class)
    public Result handleBusinessException(BusinessException ex) {
        log.warn("业务异常：{}", ex.getMessage());
        return Result.fail(409, ex.getMessage());
    }

    /**
     * 处理运行时异常（含业务异常）
     * <p>
     * 捕获所有运行时异常。当 BusinessException 类存在时，Spring 会优先匹配
     * 更具体的 BusinessException handler（如果有单独定义的话）。
     * 由于当前项目尚未定义独立的 BusinessException 类，所有运行时异常统一
     * 返回 409 状态码并将异常消息透传给前端。
     * <p>
     * 注意：DuplicateKeyException 是 DataAccessException（继承自 RuntimeException）
     * 的子类，但由于上方有更具体的 @ExceptionHandler(DuplicateKeyException.class)，
     * Spring 会优先将其路由到 handleDuplicateKeyException，不会进入本方法。
     *
     * @param ex 运行时异常，包含业务错误描述信息
     * @return Result — code=409，message=异常中的错误描述消息
     */
    @ExceptionHandler(RuntimeException.class)
    public Result handleRuntimeException(RuntimeException ex) {
        log.warn("业务/运行时异常：{}", ex.getMessage(), ex);
        return Result.fail(409, ex.getMessage());
    }

    /**
     * 处理所有未捕获的通用异常（最终兜底）
     * <p>
     * 作为最后的兜底处理器，捕获上述特定处理器未覆盖的所有异常
     * （主要是非运行时的受检异常），防止异常堆栈信息直接暴露给前端。
     * 日志中记录完整的异常堆栈 trace，便于运维人员问题排查和定位。
     *
     * @param ex 未被上述特定处理器捕获的异常
     * @return Result — code=500，message="服务器内部错误：" + 异常简要消息
     */
    @ExceptionHandler(Exception.class)
    public Result handleException(Exception ex) {
        // 记录完整堆栈，便于排查
        log.error("服务器内部错误", ex);
        return Result.fail(500, "服务器内部错误：" + ex.getMessage());
    }
}
