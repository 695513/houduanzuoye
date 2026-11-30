package com.lab.module.repair.service;

import com.lab.common.BusinessException;
import com.lab.common.ErrorCode;
import com.lab.module.device.entity.Device;
import com.lab.module.device.entity.DeviceStatus;
import com.lab.module.device.mapper.DeviceMapper;
import com.lab.module.repair.dto.RepairCreateRequest;
import com.lab.module.repair.entity.RepairTicket;
import com.lab.module.repair.mapper.RepairTicketMapper;
import com.lab.module.system.entity.SysUser;
import com.lab.module.system.mapper.SysRoleMapper;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RepairServiceTest {

    @Mock
    private RepairTicketMapper repairTicketMapper;
    @Mock
    private DeviceMapper deviceMapper;
    @Mock
    private SysUserMapper userMapper;
    @Mock
    private SysRoleMapper roleMapper;

    @InjectMocks
    private RepairService repairService;

    @BeforeEach
    void setUp() {
        loginAs(4L, "student");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void loginAs(Long id, String username) {
        LoginUser user = new LoginUser(id, username, "陆同学", 0,
                List.of("STUDENT"), Set.of("repair:create"));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, List.of()));
    }

    private Device device(String status) {
        Device d = new Device();
        d.setId(1L);
        d.setAssetNo("MIC-001");
        d.setName("显微镜");
        d.setStatus(status);
        return d;
    }

    private RepairTicket ticket(Long id, String status, Long assigneeId) {
        RepairTicket t = new RepairTicket();
        t.setId(id);
        t.setTicketNo("RP2026" + id);
        t.setDeviceId(1L);
        t.setAssigneeId(assigneeId);
        t.setStatus(status);
        return t;
    }

    @Test
    @DisplayName("报修：设备不存在返回 404")
    void create_deviceNotFound() {
        when(deviceMapper.selectById(1L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> repairService.create(new RepairCreateRequest(1L, "不启动")));

        assertEquals(ErrorCode.NOT_FOUND, ex.getErrorCode());
    }

    @Test
    @DisplayName("报修：已报废设备不能报修")
    void create_scrapped() {
        when(deviceMapper.selectById(1L)).thenReturn(device(DeviceStatus.SCRAPPED.name()));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> repairService.create(new RepairCreateRequest(1L, "不启动")));

        assertEquals(ErrorCode.BUSINESS_ERROR, ex.getErrorCode());
    }

    @Test
    @DisplayName("报修：设备已借出时拒绝，避免覆盖借用单的设备状态")
    void create_borrowedDevice() {
        when(deviceMapper.selectById(1L)).thenReturn(device(DeviceStatus.BORROWED.name()));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> repairService.create(new RepairCreateRequest(1L, "屏幕碎了")));

        assertEquals(ErrorCode.BUSINESS_ERROR, ex.getErrorCode());
        verify(repairTicketMapper, never()).insert(any(RepairTicket.class));
        verify(deviceMapper, never()).updateById(any(Device.class));
    }

    @Test
    @DisplayName("报修：同一设备已有未完成工单时拒绝重复报修")
    void create_hasOpenTicket() {
        when(deviceMapper.selectById(1L)).thenReturn(device(DeviceStatus.AVAILABLE.name()));
        when(repairTicketMapper.selectCount(any())).thenReturn(1L);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> repairService.create(new RepairCreateRequest(1L, "异响")));

        assertEquals(ErrorCode.BUSINESS_ERROR, ex.getErrorCode());
        verify(repairTicketMapper, never()).insert(any(RepairTicket.class));
    }

    @Test
    @DisplayName("报修：正常提交，设备置为维修中")
    void create_success() {
        when(deviceMapper.selectById(1L)).thenReturn(device(DeviceStatus.AVAILABLE.name()));
        when(repairTicketMapper.selectCount(any())).thenReturn(0L);

        repairService.create(new RepairCreateRequest(1L, "异响"));

        verify(repairTicketMapper).insert(any(RepairTicket.class));
        verify(deviceMapper).updateById(any(Device.class));
    }

    @Test
    @DisplayName("派单：维修员不存在时拒绝")
    void assign_assigneeNotFound() {
        when(repairTicketMapper.selectById(1L)).thenReturn(ticket(1L, "REPORTED", null));
        when(userMapper.selectById(99L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> repairService.assign(1L, 99L));

        assertEquals(ErrorCode.PARAM_ERROR, ex.getErrorCode());
    }

    @Test
    @DisplayName("派单：正常派给维修员")
    void assign_success() {
        when(repairTicketMapper.selectById(1L)).thenReturn(ticket(1L, "REPORTED", null));
        SysUser repairer = new SysUser();
        repairer.setId(3L);
        repairer.setUsername("repairer");
        when(userMapper.selectById(3L)).thenReturn(repairer);
        when(roleMapper.selectRoleCodesByUserId(3L)).thenReturn(List.of("REPAIRER"));

        repairService.assign(1L, 3L);

        verify(repairTicketMapper).updateById(any(RepairTicket.class));
    }

    @Test
    @DisplayName("派单：被指派人没有维修员角色时拒绝，且不落库")
    void assign_notRepairer() {
        when(repairTicketMapper.selectById(1L)).thenReturn(ticket(1L, "REPORTED", null));
        SysUser student = new SysUser();
        student.setId(4L);
        student.setUsername("student");
        when(userMapper.selectById(4L)).thenReturn(student);
        when(roleMapper.selectRoleCodesByUserId(4L)).thenReturn(List.of("STUDENT"));

        BusinessException ex = assertThrows(BusinessException.class, () -> repairService.assign(1L, 4L));

        assertEquals(ErrorCode.PARAM_ERROR, ex.getErrorCode());
        verify(repairTicketMapper, never()).updateById(any(RepairTicket.class));
    }

    @Test
    @DisplayName("完成维修：只能完成派给自己的工单")
    void complete_notAssignee() {
        when(repairTicketMapper.selectById(2L)).thenReturn(ticket(2L, "ASSIGNED", 3L));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> repairService.complete(2L, "已换目镜"));

        assertEquals(ErrorCode.FORBIDDEN, ex.getErrorCode());
    }

    @Test
    @DisplayName("完成维修：维修员本人可以完成并填写结果")
    void complete_success() {
        loginAs(3L, "repairer");
        when(repairTicketMapper.selectById(2L)).thenReturn(ticket(2L, "ASSIGNED", 3L));

        repairService.complete(2L, "更换电源保险丝");

        verify(repairTicketMapper).updateById(any(RepairTicket.class));
    }

    @Test
    @DisplayName("验收关闭：工单关闭后设备恢复可借")
    void close_success() {
        when(repairTicketMapper.selectById(2L)).thenReturn(ticket(2L, "FIXED", 3L));

        repairService.close(2L);

        verify(repairTicketMapper).updateById(any(RepairTicket.class));
        verify(deviceMapper).updateById(any(Device.class));
    }

    @Test
    @DisplayName("派单：已关闭的工单不能再派单（非法跳转）")
    void assign_illegalTransition() {
        when(repairTicketMapper.selectById(3L)).thenReturn(ticket(3L, "CLOSED", 3L));

        BusinessException ex = assertThrows(BusinessException.class, () -> repairService.assign(3L, 3L));

        assertEquals(ErrorCode.BUSINESS_ERROR, ex.getErrorCode());
    }
}
