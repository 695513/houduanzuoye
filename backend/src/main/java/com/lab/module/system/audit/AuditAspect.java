package com.lab.module.system.audit;

import com.lab.common.audit.AuditLog;
import com.lab.common.Result;
import com.lab.module.system.service.OperationLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 审计日志切面：拦截 {@link AuditLog} 注解的方法，在方法**成功返回后**写一条操作日志。
 * <p>
 * 放在最低优先级，保证业务事务与异常处理先完成；日志写入失败只打 warn，
 * 不影响接口正常返回（审计是旁路能力，不该成为新的故障点）。
 * 目标 ID 优先取方法参数里的第一个数字型参数（通常是路径变量 id）；
 * 新增类接口没有路径 id 时，取返回体 Result.data 里的新记录 id；都取不到才记 null。
 */
@Slf4j
@Aspect
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
@RequiredArgsConstructor
public class AuditAspect {

    private final OperationLogService operationLogService;

    @AfterReturning(pointcut = "@annotation(auditLog)", returning = "result")
    public void afterReturning(JoinPoint joinPoint, AuditLog auditLog, Object result) {
        try {
            Long targetId = resolveTargetId(joinPoint.getArgs());
            if (targetId == null) {
                // 新增类接口没有路径 id，从 Result.data 里取回刚写入的新 id
                targetId = extractId(result);
            }
            operationLogService.record(auditLog.action(), auditLog.targetType(),
                    targetId, auditLog.detail());
        } catch (Exception e) {
            log.warn("写入操作日志失败：{} {}", auditLog.action(), e.getMessage());
        }
    }

    private static Long extractId(Object result) {
        if (result instanceof Result<?> r && r.data() instanceof Number number) {
            return number.longValue();
        }
        return null;
    }

    private static Long resolveTargetId(Object[] args) {
        if (args == null) {
            return null;
        }
        for (Object arg : args) {
            if (arg instanceof Number number) {
                return number.longValue();
            }
        }
        return null;
    }
}
