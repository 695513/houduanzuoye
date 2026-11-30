package com.lab.module.repair.service;

import com.lab.common.BusinessException;
import com.lab.common.ErrorCode;
import com.lab.module.device.mapper.DeviceMapper;
import com.lab.module.repair.entity.RepairTicket;
import com.lab.module.repair.mapper.RepairTicketMapper;
import com.lab.module.system.mapper.SysUserMapper;
import com.lab.security.LoginUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RepairServiceTest {

    @Mock
    private RepairTicketMapper repairTicketMapper;
    @Mock
    private DeviceMapper deviceMapper;
    @Mock
    private SysUserMapper userMapper;

    @InjectMocks
    private RepairService repairService;

    @BeforeEach
    void setUp() {
        LoginUser user = new LoginUser(4L, "student", "陆同学", 0,
                List.of("STUDENT"), Set.of("repair:create"));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, List.of()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("完成维修：只能完成派给自己的工单")
    void complete_notAssignee() {
        RepairTicket ticket = new RepairTicket();
        ticket.setId(2L);
        ticket.setTicketNo("RP20261130000002");
        ticket.setDeviceId(2L);
        ticket.setAssigneeId(3L);
        ticket.setStatus("ASSIGNED");
        when(repairTicketMapper.selectById(2L)).thenReturn(ticket);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> repairService.complete(2L, "已换目镜"));

        assertEquals(ErrorCode.FORBIDDEN, ex.getErrorCode());
    }

    @Test
    @DisplayName("派单：已关闭的工单不能再派单（非法跳转）")
    void assign_illegalTransition() {
        RepairTicket ticket = new RepairTicket();
        ticket.setId(3L);
        ticket.setTicketNo("RP20261130000003");
        ticket.setDeviceId(6L);
        ticket.setStatus("CLOSED");
        when(repairTicketMapper.selectById(3L)).thenReturn(ticket);

        BusinessException ex = assertThrows(BusinessException.class, () -> repairService.assign(3L, 3L));

        assertEquals(ErrorCode.BUSINESS_ERROR, ex.getErrorCode());
    }
}
