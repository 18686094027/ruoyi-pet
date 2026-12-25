package org.dromara.biz.common.exception;

import lombok.extern.slf4j.Slf4j;
import org.dromara.biz.common.result.R;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 业务异常处理器
 * <p>
 * 优先级高于 {@code ruoyi-common-web} 的 {@code GlobalExceptionHandler}，
 * 避免业务异常被 {@code handleRuntimeException} 吞成"发生未知异常"。
 */
@Slf4j
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class BizExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public R<Void> handleBusinessException(BusinessException e) {
        log.warn("业务异常: {}", e.getMessage());
        return R.fail(e.getCode(), e.getMessage());
    }
}
