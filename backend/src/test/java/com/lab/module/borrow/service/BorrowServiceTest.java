package com.lab.module.borrow.service;

import com.lab.common.BusinessException;
import com.lab.common.ErrorCode;
import com.lab.module.borrow.dto.BorrowCreateRequest;
import com.lab.module.borrow.entity.BorrowOrder;
import com.lab.module.borrow.mapper.BorrowOrderMapper;
import com.lab.module.device.entity.Device;
import com.lab.module.device.entity.DeviceStatus;
import com.lab.module.device.mapper.DeviceMapper;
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
class BorrowServiceTest {

    @Mock
    private BorrowOrderMapper borrowOrderMapper;
    @Mock
    private DeviceMapper deviceMapper;
    @Mock
    private SysUserMapper userMapper;

    @InjectMocks
    private BorrowService borrowService;

    @BeforeEach
    void setUp() {
        loginAs(4L, "student");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void loginAs(Long userId, String username) {
        LoginUser user = new LoginUser(userId, username, "陆同学", 0,
                List.of("STUDENT"), Set.of("borrow:create"));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, List.of()));
    }

    private Device device(String status) {
        Device device = new Device();
        device.setId(1L);
        device.setAssetNo("MIC-001");
        device.setName("生物显微镜");
        device.setStatus(status);
        return device;
    }

    @Test
    @DisplayName("提交借用：设备不可借时拒绝")
    void create_deviceNotAvailable() {
        when(deviceMapper.selectById(1L)).thenReturn(device(DeviceStatus.BORROWED.name()));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> borrowService.create(new BorrowCreateRequest(1L, "做实验", 7)));

        assertEquals(ErrorCode.BUSINESS_ERROR, ex.getErrorCode());
        verify(borrowOrderMapper, never()).insert(any(BorrowOrder.class));
    }

    @Test
    @DisplayName("提交借用：设备可借时落库，并把设备改成借出")
    void create_success() {
        when(deviceMapper.selectById(1L)).thenReturn(device(DeviceStatus.AVAILABLE.name()));

        borrowService.create(new BorrowCreateRequest(1L, "做实验", 3));

        verify(borrowOrderMapper).insert(any(BorrowOrder.class));
        verify(deviceMapper).updateById(any(Device.class));
    }

    @Test
    @DisplayName("撤销：只能撤销自己的借用单")
    void cancel_othersOrder() {
        BorrowOrder order = new BorrowOrder();
        order.setId(9L);
        order.setOrderNo("BO20261130000009");
        order.setUserId(5L);
        order.setDeviceId(1L);
        order.setStatus("PENDING");
        when(borrowOrderMapper.selectById(9L)).thenReturn(order);

        BusinessException ex = assertThrows(BusinessException.class, () -> borrowService.cancel(9L));

        assertEquals(ErrorCode.FORBIDDEN, ex.getErrorCode());
        verify(borrowOrderMapper, never()).updateById(any(BorrowOrder.class));
    }

    @Test
    @DisplayName("归还：已归还的单据不能再次归还（非法跳转）")
    void giveBack_illegalTransition() {
        BorrowOrder order = new BorrowOrder();
        order.setId(6L);
        order.setOrderNo("BO20261130000006");
        order.setUserId(4L);
        order.setDeviceId(1L);
        order.setStatus("RETURNED");
        when(borrowOrderMapper.selectById(6L)).thenReturn(order);

        BusinessException ex = assertThrows(BusinessException.class, () -> borrowService.giveBack(6L));

        assertEquals(ErrorCode.BUSINESS_ERROR, ex.getErrorCode());
    }
}
