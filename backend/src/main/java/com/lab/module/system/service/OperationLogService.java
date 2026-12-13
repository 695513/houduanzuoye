package com.lab.module.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.common.PageQuery;
import com.lab.common.PageResult;
import com.lab.module.system.dto.OperationLogVO;
import com.lab.module.system.entity.OperationLog;
import com.lab.module.system.mapper.OperationLogMapper;
import com.lab.security.LoginUser;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 审计日志读写：写入由 {@code AuditAspect} 调用，查询供管理员界面使用。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OperationLogService {

    private final OperationLogMapper logMapper;

    /**
     * 写入一条操作日志。当前请求没有登录用户（例如启动期的后台任务）时直接跳过，
     * 不抛异常——审计日志永远不应该让业务操作失败。
     */
    public void record(String action, String targetType, Long targetId, String detail) {
        LoginUser user = currentUserOrNull();
        if (user == null) {
            return;
        }
        OperationLog entity = new OperationLog();
        entity.setUserId(user.id());
        entity.setUsername(user.username());
        entity.setAction(action);
        entity.setTargetType(StringUtils.hasText(targetType) ? targetType : null);
        entity.setTargetId(targetId);
        entity.setDetail(StringUtils.hasText(detail) ? detail : null);
        entity.setIp(currentIp());
        entity.setCreatedAt(LocalDateTime.now());
        logMapper.insert(entity);
        log.debug("操作日志已写入：{} {} {}", user.username(), action, targetId);
    }

    public PageResult<OperationLogVO> page(long page, long size, String action, String username,
                                           LocalDateTime start, LocalDateTime end) {
        long current = PageQuery.page(page);
        long pageSize = PageQuery.size(size);

        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<OperationLog>()
                .like(StringUtils.hasText(action), OperationLog::getAction, action)
                .like(StringUtils.hasText(username), OperationLog::getUsername, username)
                .ge(start != null, OperationLog::getCreatedAt, start)
                .le(end != null, OperationLog::getCreatedAt, end)
                .orderByDesc(OperationLog::getCreatedAt)
                .orderByDesc(OperationLog::getId);

        Page<OperationLog> result = logMapper.selectPage(new Page<>(current, pageSize), wrapper);
        List<OperationLogVO> records = result.getRecords().stream().map(OperationLogService::toVO).toList();
        return PageResult.of(result.getTotal(), current, pageSize, records);
    }

    private static OperationLogVO toVO(OperationLog log) {
        return new OperationLogVO(log.getId(), log.getUserId(), log.getUsername(), log.getAction(),
                log.getTargetType(), log.getTargetId(), log.getDetail(), log.getIp(), log.getCreatedAt());
    }

    private static LoginUser currentUserOrNull() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof LoginUser user)) {
            return null;
        }
        return user;
    }

    /** 取请求来源 IP；X-Forwarded-For 取第一个，取不到就退回直连地址 */
    private static String currentIp() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            return null;
        }
        HttpServletRequest request = attributes.getRequest();
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwarded)) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
