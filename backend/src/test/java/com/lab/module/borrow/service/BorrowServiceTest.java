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
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.dao.DuplicateKeyException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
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
        loginAs(4L, "student", false);
        lenient().when(borrowOrderMapper.updateByIdAndStatus(any(BorrowOrder.class), anyString()))
                .thenReturn(1);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void loginAs(Long userId, String username, boolean withListPermission) {
        Set<String> perms = withListPermission
                ? Set.of("borrow:create", "borrow:mine", "borrow:cancel", "borrow:list")
                : Set.of("borrow:create", "borrow:mine", "borrow:cancel");
        LoginUser user = new LoginUser(userId, username, "陆同学", 0, List.of("STUDENT"), perms);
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

    private BorrowOrder order(Long id, Long userId, String status) {
        BorrowOrder order = new BorrowOrder();
        order.setId(id);
        order.setOrderNo("BO2026" + id);
        order.setUserId(userId);
        order.setDeviceId(1L);
        order.setStatus(status);
        return order;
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
        when(deviceMapper.updateStatusIfOld(1L, "AVAILABLE", "BORROWED")).thenReturn(1);

        borrowService.create(new BorrowCreateRequest(1L, "做实验", 3));

        verify(borrowOrderMapper).insert(any(BorrowOrder.class));
        verify(deviceMapper).updateStatusIfOld(1L, "AVAILABLE", "BORROWED");
        verify(deviceMapper, never()).updateById(any(Device.class));
    }

    @Test
    @DisplayName("提交借用：设备已被并发抢占（CAS 返回 0）时拒绝且不落库")
    void create_casFailed() {
        when(deviceMapper.selectById(1L)).thenReturn(device(DeviceStatus.AVAILABLE.name()));
        when(deviceMapper.updateStatusIfOld(1L, "AVAILABLE", "BORROWED")).thenReturn(0);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> borrowService.create(new BorrowCreateRequest(1L, "做实验", 3)));

        assertEquals(ErrorCode.BUSINESS_ERROR, ex.getErrorCode());
        verify(borrowOrderMapper, never()).insert(any(BorrowOrder.class));
    }

    @Test
    @DisplayName("提交借用：同一 Idempotency-Key 重复提交返回原单号，不重复扣设备")
    void create_idempotentReplay() {
        BorrowOrder existing = order(99L, 4L, "PENDING");
        existing.setDeviceId(1L);
        existing.setRequestId("key-1");
        when(borrowOrderMapper.selectOne(any())).thenReturn(existing);

        Long id = borrowService.create(new BorrowCreateRequest(1L, "做实验", 3), "key-1");

        assertEquals(99L, id);
        verify(borrowOrderMapper, never()).insert(any(BorrowOrder.class));
        verify(deviceMapper, never()).updateStatusIfOld(any(), anyString(), anyString());
    }

    @Test
    @DisplayName("提交借用：Idempotency-Key 已被其他设备占用时返回 409")
    void create_idempotencyKeyConflict() {
        BorrowOrder existing = order(99L, 4L, "PENDING");
        existing.setDeviceId(2L);
        existing.setRequestId("key-1");
        when(borrowOrderMapper.selectOne(any())).thenReturn(existing);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> borrowService.create(new BorrowCreateRequest(1L, "做实验", 3), "key-1"));

        assertEquals(ErrorCode.CONFLICT, ex.getErrorCode());
    }

    @Test
    @DisplayName("提交借用：Idempotency-Key 超长时返回参数错误")
    void create_idempotencyKeyTooLong() {
        String longKey = "k".repeat(65);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> borrowService.create(new BorrowCreateRequest(1L, "做实验", 3), longKey));

        assertEquals(ErrorCode.PARAM_ERROR, ex.getErrorCode());
        verify(borrowOrderMapper, never()).selectOne(any());
    }

    @Test
    @DisplayName("提交借用：唯一键冲突（并发重复提交）时返回 409")
    void create_duplicateKeyConflict() {
        when(deviceMapper.selectById(1L)).thenReturn(device(DeviceStatus.AVAILABLE.name()));
        when(deviceMapper.updateStatusIfOld(1L, "AVAILABLE", "BORROWED")).thenReturn(1);
        when(borrowOrderMapper.insert(any(BorrowOrder.class))).thenThrow(new DuplicateKeyException("dup"));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> borrowService.create(new BorrowCreateRequest(1L, "做实验", 3), "key-2"));

        assertEquals(ErrorCode.CONFLICT, ex.getErrorCode());
    }

    @Test
    @DisplayName("审批通过：待审批的单据变成已通过")
    void approve_success() {
        when(borrowOrderMapper.selectById(6L)).thenReturn(order(6L, 4L, "PENDING"));

        borrowService.approve(6L);

        verify(borrowOrderMapper).updateByIdAndStatus(any(BorrowOrder.class), eq("PENDING"));
    }

    @Test
    @DisplayName("审批通过：并发下状态已被别人改掉（CAS 返回 0）时返回 409")
    void approve_concurrentConflict() {
        when(borrowOrderMapper.selectById(6L)).thenReturn(order(6L, 4L, "PENDING"));
        when(borrowOrderMapper.updateByIdAndStatus(any(BorrowOrder.class), eq("PENDING"))).thenReturn(0);

        BusinessException ex = assertThrows(BusinessException.class, () -> borrowService.approve(6L));

        assertEquals(ErrorCode.CONFLICT, ex.getErrorCode());
    }

    @Test
    @DisplayName("驳回：单据变成已驳回，设备回到可借")
    void reject_success() {
        when(borrowOrderMapper.selectById(7L)).thenReturn(order(7L, 4L, "PENDING"));

        borrowService.reject(7L, "设备已预约");

        verify(borrowOrderMapper).updateByIdAndStatus(any(BorrowOrder.class), eq("PENDING"));
        verify(deviceMapper).updateById(any(Device.class));
    }

    @Test
    @DisplayName("确认领用：已通过变成已借出")
    void pickup_success() {
        when(borrowOrderMapper.selectById(8L)).thenReturn(order(8L, 4L, "APPROVED"));

        borrowService.pickup(8L);

        verify(borrowOrderMapper).updateByIdAndStatus(any(BorrowOrder.class), eq("APPROVED"));
    }

    @Test
    @DisplayName("撤销：只能撤销自己的借用单")
    void cancel_othersOrder() {
        when(borrowOrderMapper.selectById(9L)).thenReturn(order(9L, 5L, "PENDING"));

        BusinessException ex = assertThrows(BusinessException.class, () -> borrowService.cancel(9L));

        assertEquals(ErrorCode.FORBIDDEN, ex.getErrorCode());
        verify(borrowOrderMapper, never()).updateByIdAndStatus(any(BorrowOrder.class), anyString());
    }

    @Test
    @DisplayName("详情：没有全局查看权限的人不能看别人的单")
    void detail_forbidden() {
        when(borrowOrderMapper.selectById(9L)).thenReturn(order(9L, 5L, "PENDING"));

        BusinessException ex = assertThrows(BusinessException.class, () -> borrowService.detail(9L));

        assertEquals(ErrorCode.FORBIDDEN, ex.getErrorCode());
    }

    @Test
    @DisplayName("归还：已归还的单据不能再次归还（非法跳转）")
    void giveBack_illegalTransition() {
        when(borrowOrderMapper.selectById(6L)).thenReturn(order(6L, 4L, "RETURNED"));

        BusinessException ex = assertThrows(BusinessException.class, () -> borrowService.giveBack(6L));

        assertEquals(ErrorCode.BUSINESS_ERROR, ex.getErrorCode());
    }

    @Test
    @DisplayName("归还：已借出 -> 已归还，设备回到可借")
    void giveBack_success() {
        when(borrowOrderMapper.selectById(6L)).thenReturn(order(6L, 4L, "BORROWED"));

        borrowService.giveBack(6L);

        ArgumentCaptor<BorrowOrder> orderCaptor = ArgumentCaptor.forClass(BorrowOrder.class);
        verify(borrowOrderMapper).updateByIdAndStatus(orderCaptor.capture(), eq("BORROWED"));
        assertEquals("RETURNED", orderCaptor.getValue().getStatus());
        assertNotNull(orderCaptor.getValue().getReturnAt());

        ArgumentCaptor<Device> deviceCaptor = ArgumentCaptor.forClass(Device.class);
        verify(deviceMapper).updateById(deviceCaptor.capture());
        assertEquals(DeviceStatus.AVAILABLE.name(), deviceCaptor.getValue().getStatus());
    }

    @Test
    @DisplayName("归还：逾期单据也可以归还（OVERDUE -> RETURNED），设备回到可借")
    void giveBack_overdue() {
        when(borrowOrderMapper.selectById(6L)).thenReturn(order(6L, 4L, "OVERDUE"));

        borrowService.giveBack(6L);

        ArgumentCaptor<BorrowOrder> orderCaptor = ArgumentCaptor.forClass(BorrowOrder.class);
        verify(borrowOrderMapper).updateByIdAndStatus(orderCaptor.capture(), eq("OVERDUE"));
        assertEquals("RETURNED", orderCaptor.getValue().getStatus());
        verify(deviceMapper).updateById(any(Device.class));
    }

    @Test
    @DisplayName("撤销：撤销自己的待审批单后设备回到可借")
    void cancel_ownOrder() {
        when(borrowOrderMapper.selectById(9L)).thenReturn(order(9L, 4L, "PENDING"));

        borrowService.cancel(9L);

        ArgumentCaptor<BorrowOrder> orderCaptor = ArgumentCaptor.forClass(BorrowOrder.class);
        verify(borrowOrderMapper).updateByIdAndStatus(orderCaptor.capture(), eq("PENDING"));
        assertEquals("CANCELLED", orderCaptor.getValue().getStatus());
        verify(deviceMapper).updateById(any(Device.class));
    }

    @Test
    @DisplayName("审批：已通过的单据不能重复审批")
    void approve_illegalTransition() {
        when(borrowOrderMapper.selectById(6L)).thenReturn(order(6L, 4L, "APPROVED"));

        BusinessException ex = assertThrows(BusinessException.class, () -> borrowService.approve(6L));

        assertEquals(ErrorCode.BUSINESS_ERROR, ex.getErrorCode());
        verify(borrowOrderMapper, never()).updateByIdAndStatus(any(BorrowOrder.class), anyString());
    }

    @Test
    @DisplayName("详情：单据不存在时返回 404 语义")
    void detail_notFound() {
        when(borrowOrderMapper.selectById(404L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> borrowService.detail(404L));

        assertEquals(ErrorCode.NOT_FOUND, ex.getErrorCode());
    }

    @Test
    @DisplayName("逾期扫描：没有超期单据时不做任何更新")
    void markOverdue_none() {
        when(borrowOrderMapper.selectList(any())).thenReturn(List.of());

        int count = borrowService.markOverdue();

        assertEquals(0, count);
        verify(borrowOrderMapper, never()).updateByIdAndStatus(any(BorrowOrder.class), anyString());
    }

    @Test
    @DisplayName("逾期扫描：超期单据全部置为 OVERDUE 并返回条数")
    void markOverdue_marksAll() {
        BorrowOrder first = order(11L, 4L, "BORROWED");
        first.setDueAt(LocalDateTime.now().minusDays(2));
        BorrowOrder second = order(12L, 5L, "BORROWED");
        second.setDueAt(LocalDateTime.now().minusHours(1));
        when(borrowOrderMapper.selectList(any())).thenReturn(List.of(first, second));

        int count = borrowService.markOverdue();

        assertEquals(2, count);
        ArgumentCaptor<BorrowOrder> captor = ArgumentCaptor.forClass(BorrowOrder.class);
        verify(borrowOrderMapper, times(2)).updateByIdAndStatus(captor.capture(), eq("BORROWED"));
        assertTrue(captor.getAllValues().stream()
                .allMatch(o -> "OVERDUE".equals(o.getStatus())));
    }

    // ------------------------------------------------------------------
    // 续借
    // ------------------------------------------------------------------

    private BorrowOrder borrowedOrder(Long id, Long userId, int renewCount, LocalDateTime dueAt) {
        BorrowOrder order = order(id, userId, "BORROWED");
        order.setRenewCount(renewCount);
        order.setDueAt(dueAt);
        return order;
    }

    @Test
    @DisplayName("续借：已借出且未逾期时顺延 7 天，续借次数 +1")
    void renew_success() {
        LocalDateTime dueAt = LocalDateTime.now().plusDays(3);
        when(borrowOrderMapper.selectById(20L)).thenReturn(borrowedOrder(20L, 4L, 0, dueAt));

        borrowService.renew(20L);

        ArgumentCaptor<BorrowOrder> captor = ArgumentCaptor.forClass(BorrowOrder.class);
        verify(borrowOrderMapper).updateByIdAndStatus(captor.capture(), eq("BORROWED"));
        BorrowOrder update = captor.getValue();
        assertEquals(1, update.getRenewCount());
        assertEquals(dueAt.plusDays(7), update.getDueAt());
    }

    @Test
    @DisplayName("续借：只能续借自己的借用单")
    void renew_othersOrder() {
        when(borrowOrderMapper.selectById(21L))
                .thenReturn(borrowedOrder(21L, 5L, 0, LocalDateTime.now().plusDays(3)));

        BusinessException ex = assertThrows(BusinessException.class, () -> borrowService.renew(21L));

        assertEquals(ErrorCode.FORBIDDEN, ex.getErrorCode());
        verify(borrowOrderMapper, never()).updateByIdAndStatus(any(BorrowOrder.class), anyString());
    }

    @Test
    @DisplayName("续借：非已借出状态不能续借")
    void renew_notBorrowed() {
        when(borrowOrderMapper.selectById(22L)).thenReturn(order(22L, 4L, "PENDING"));

        BusinessException ex = assertThrows(BusinessException.class, () -> borrowService.renew(22L));

        assertEquals(ErrorCode.BUSINESS_ERROR, ex.getErrorCode());
        verify(borrowOrderMapper, never()).updateByIdAndStatus(any(BorrowOrder.class), anyString());
    }

    @Test
    @DisplayName("续借：已过应归还时间的单据不能续借")
    void renew_overdue() {
        when(borrowOrderMapper.selectById(23L))
                .thenReturn(borrowedOrder(23L, 4L, 0, LocalDateTime.now().minusHours(2)));

        BusinessException ex = assertThrows(BusinessException.class, () -> borrowService.renew(23L));

        assertEquals(ErrorCode.BUSINESS_ERROR, ex.getErrorCode());
        verify(borrowOrderMapper, never()).updateByIdAndStatus(any(BorrowOrder.class), anyString());
    }

    @Test
    @DisplayName("续借：用满 2 次后不能再续借")
    void renew_maxTimes() {
        when(borrowOrderMapper.selectById(24L))
                .thenReturn(borrowedOrder(24L, 4L, 2, LocalDateTime.now().plusDays(1)));

        BusinessException ex = assertThrows(BusinessException.class, () -> borrowService.renew(24L));

        assertEquals(ErrorCode.BUSINESS_ERROR, ex.getErrorCode());
        verify(borrowOrderMapper, never()).updateByIdAndStatus(any(BorrowOrder.class), anyString());
    }
}
