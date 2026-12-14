package com.lab.module.system.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.common.PageResult;
import com.lab.module.system.dto.OperationLogVO;
import com.lab.module.system.entity.OperationLog;
import com.lab.module.system.mapper.OperationLogMapper;
import com.lab.security.LoginUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OperationLogServiceTest {

    @Mock
    private OperationLogMapper logMapper;

    @InjectMocks
    private OperationLogService operationLogService;

    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        loginAs(4L, "student");
        request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.8");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        RequestContextHolder.resetRequestAttributes();
    }

    private void loginAs(Long userId, String username) {
        LoginUser user = new LoginUser(userId, username, "陆同学", 0, List.of("STUDENT"), Set.of());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, List.of()));
    }

    @Test
    @DisplayName("写入日志：记录当前用户、动作、目标与来源 IP")
    void record_success() {
        operationLogService.record("BORROW_APPROVE", "BORROW_ORDER", 1L, "审批通过借用单");

        ArgumentCaptor<OperationLog> captor = ArgumentCaptor.forClass(OperationLog.class);
        verify(logMapper).insert(captor.capture());
        OperationLog saved = captor.getValue();
        assertEquals(4L, saved.getUserId());
        assertEquals("student", saved.getUsername());
        assertEquals("BORROW_APPROVE", saved.getAction());
        assertEquals("BORROW_ORDER", saved.getTargetType());
        assertEquals(1L, saved.getTargetId());
        assertEquals("10.0.0.8", saved.getIp());
        assertEquals("审批通过借用单", saved.getDetail());
    }

    @Test
    @DisplayName("写入日志：优先使用 X-Forwarded-For 的第一个地址")
    void record_forwardedIp() {
        request.addHeader("X-Forwarded-For", "203.0.113.9, 10.0.0.8");

        operationLogService.record("USER_DELETE", "USER", 9L, "删除用户");

        ArgumentCaptor<OperationLog> captor = ArgumentCaptor.forClass(OperationLog.class);
        verify(logMapper).insert(captor.capture());
        assertEquals("203.0.113.9", captor.getValue().getIp());
    }

    @Test
    @DisplayName("写入日志：没有登录用户时直接跳过，不影响调用方")
    void record_anonymous_skipped() {
        SecurityContextHolder.clearContext();

        operationLogService.record("SYSTEM_TASK", "BORROW_ORDER", null, "定时任务");

        verify(logMapper, never()).insert(any(OperationLog.class));
    }

    @Test
    @DisplayName("查询日志：分页参数收口（page<1 归 1，size>100 归 100）并映射 VO")
    void page_clampsAndMaps() {
        OperationLog entity = new OperationLog();
        entity.setId(3L);
        entity.setUserId(2L);
        entity.setUsername("labadmin");
        entity.setAction("BORROW_REJECT");
        entity.setTargetType("BORROW_ORDER");
        entity.setTargetId(4L);
        entity.setDetail("驳回借用申请");
        entity.setIp("127.0.0.1");
        Page<OperationLog> page = new Page<>(1, 100);
        page.setRecords(List.of(entity));
        page.setTotal(1);
        when(logMapper.selectPage(any(), any())).thenReturn(page);

        PageResult<OperationLogVO> result = operationLogService.page(0, 100000, "BORROW", null, null, null);

        assertEquals(1, result.total());
        assertEquals(1, result.page());
        assertEquals(100, result.size());
        OperationLogVO vo = result.records().get(0);
        assertEquals("labadmin", vo.username());
        assertEquals("BORROW_REJECT", vo.action());
        assertEquals(4L, vo.targetId());
    }

    @Test
    @DisplayName("查询日志：没有筛选条件时也能正常返回空页")
    void page_empty() {
        Page<OperationLog> page = new Page<>(1, 10);
        page.setRecords(List.of());
        page.setTotal(0);
        when(logMapper.selectPage(any(), any())).thenReturn(page);

        PageResult<OperationLogVO> result = operationLogService.page(1, 10, null, null, null, null);

        assertEquals(0, result.total());
        assertTrue(result.records().isEmpty());
    }
}
