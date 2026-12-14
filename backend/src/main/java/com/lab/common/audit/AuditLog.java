package com.lab.common.audit;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记"需要写审计日志"的接口方法。
 * <p>
 * 由 {@code AuditAspect} 在方法成功返回后统一落库：记录当前登录人、动作码、目标类型/ID、
 * 说明和来源 IP。方法抛异常（业务拒绝、参数错误等）时不会记录，保证"日志只记成功操作"。
 *
 * <pre>
 * &#64;AuditLog(action = "BORROW_APPROVE", targetType = "BORROW_ORDER", detail = "审批通过借用单")
 * </pre>
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AuditLog {

    /** 动作码，如 BORROW_APPROVE、USER_DISABLE */
    String action();

    /** 操作对象类型，如 BORROW_ORDER、DEVICE、USER */
    String targetType() default "";

    /** 人可读的说明，如"审批通过借用单" */
    String detail() default "";
}
