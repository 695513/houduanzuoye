package com.lab.module.borrow.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.common.BusinessException;
import com.lab.common.ErrorCode;
import com.lab.common.PageQuery;
import com.lab.common.PageResult;
import com.lab.module.borrow.dto.BorrowCreateRequest;
import com.lab.module.borrow.dto.BorrowVO;
import com.lab.module.borrow.entity.BorrowOrder;
import com.lab.module.borrow.entity.BorrowStatus;
import com.lab.module.borrow.mapper.BorrowOrderMapper;
import com.lab.module.device.entity.Device;
import com.lab.module.device.entity.DeviceStatus;
import com.lab.module.device.mapper.DeviceMapper;
import com.lab.module.system.entity.SysUser;
import com.lab.module.system.mapper.SysUserMapper;
import com.lab.security.LoginUser;
import com.lab.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BorrowService {

    private static final DateTimeFormatter NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    /** 单次续借顺延天数 */
    private static final int RENEW_DAYS = 7;
    /** 每张单据最多续借次数 */
    private static final int MAX_RENEW_TIMES = 2;

    private final BorrowOrderMapper borrowOrderMapper;
    private final DeviceMapper deviceMapper;
    private final SysUserMapper userMapper;

    /** 提交借用：设备必须可借，提交后设备立即置为借出，防止被重复申请 */
    @Transactional
    public Long create(BorrowCreateRequest request) {
        Device device = requireDevice(request.deviceId());
        if (!DeviceStatus.AVAILABLE.name().equals(device.getStatus())) {
            throw new BusinessException(ErrorCode.BUSINESS_ERROR, "该设备当前不可借（状态：" + device.getStatus() + "）");
        }

        int days = request.borrowDays() == null ? 7 : request.borrowDays();
        BorrowOrder order = new BorrowOrder();
        order.setOrderNo(generateOrderNo());
        order.setDeviceId(device.getId());
        order.setUserId(SecurityUtils.currentUserId());
        order.setPurpose(request.purpose());
        order.setStatus(BorrowStatus.PENDING.name());
        order.setDueAt(LocalDateTime.now().plusDays(days));
        borrowOrderMapper.insert(order);

        updateDeviceStatus(device.getId(), DeviceStatus.BORROWED);
        log.info("提交借用单 {} 设备={} 用户={}", order.getOrderNo(), device.getAssetNo(), order.getUserId());
        return order.getId();
    }

    public PageResult<BorrowVO> mine(long page, long size) {
        LambdaQueryWrapper<BorrowOrder> wrapper = new LambdaQueryWrapper<BorrowOrder>()
                .eq(BorrowOrder::getUserId, SecurityUtils.currentUserId())
                .orderByDesc(BorrowOrder::getId);
        return toPage(page, size, wrapper);
    }

    public PageResult<BorrowVO> pageAll(long page, long size, String status, String keyword) {
        LambdaQueryWrapper<BorrowOrder> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            wrapper.eq(BorrowOrder::getStatus, status);
        }
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(BorrowOrder::getOrderNo, keyword).or().like(BorrowOrder::getPurpose, keyword));
        }
        wrapper.orderByDesc(BorrowOrder::getId);
        return toPage(page, size, wrapper);
    }

    public BorrowVO detail(Long id) {
        BorrowOrder order = requireOrder(id);
        // 没有全局查看权限的，只能看自己的单
        if (!SecurityUtils.currentUser().hasPermission("borrow:list")
                && !Objects.equals(order.getUserId(), SecurityUtils.currentUserId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只能查看自己的借用单");
        }
        return toVO(order);
    }

    /** 审批通过：PENDING -> APPROVED */
    @Transactional
    public void approve(Long id) {
        BorrowOrder order = requireOrder(id);
        transfer(order, BorrowStatus.APPROVED);

        BorrowOrder update = new BorrowOrder();
        update.setId(id);
        update.setStatus(BorrowStatus.APPROVED.name());
        update.setApproveBy(SecurityUtils.currentUserId());
        update.setApproveAt(LocalDateTime.now());
        borrowOrderMapper.updateById(update);
        log.info("审批通过借用单 {}", order.getOrderNo());
    }

    /** 驳回：PENDING -> REJECTED，设备回到可借 */
    @Transactional
    public void reject(Long id, String reason) {
        BorrowOrder order = requireOrder(id);
        transfer(order, BorrowStatus.REJECTED);

        BorrowOrder update = new BorrowOrder();
        update.setId(id);
        update.setStatus(BorrowStatus.REJECTED.name());
        update.setApproveBy(SecurityUtils.currentUserId());
        update.setApproveAt(LocalDateTime.now());
        update.setRejectReason(reason);
        borrowOrderMapper.updateById(update);

        updateDeviceStatus(order.getDeviceId(), DeviceStatus.AVAILABLE);
        log.info("驳回借用单 {} 原因={}", order.getOrderNo(), reason);
    }

    /** 确认领用：APPROVED -> BORROWED，设备真正交到学生手上 */
    @Transactional
    public void pickup(Long id) {
        BorrowOrder order = requireOrder(id);
        transfer(order, BorrowStatus.BORROWED);

        BorrowOrder update = new BorrowOrder();
        update.setId(id);
        update.setStatus(BorrowStatus.BORROWED.name());
        borrowOrderMapper.updateById(update);
        log.info("确认领用借用单 {}", order.getOrderNo());
    }

    /** 确认归还：BORROWED/OVERDUE -> RETURNED，设备回到可借 */
    @Transactional
    public void giveBack(Long id) {
        BorrowOrder order = requireOrder(id);
        transfer(order, BorrowStatus.RETURNED);

        BorrowOrder update = new BorrowOrder();
        update.setId(id);
        update.setStatus(BorrowStatus.RETURNED.name());
        update.setReturnAt(LocalDateTime.now());
        borrowOrderMapper.updateById(update);

        updateDeviceStatus(order.getDeviceId(), DeviceStatus.AVAILABLE);
        log.info("确认归还借用单 {}", order.getOrderNo());
    }

    /**
     * 学生提交归还申请：BORROWED/OVERDUE -> RETURNING。
     * 提交后学生这边结束使用，设备仍需管理员验收才回到可借。
     */
    @Transactional
    public void applyReturn(Long id) {
        BorrowOrder order = requireOrder(id);
        if (!Objects.equals(order.getUserId(), SecurityUtils.currentUserId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只能归还自己的借用单");
        }
        transfer(order, BorrowStatus.RETURNING);

        BorrowOrder update = new BorrowOrder();
        update.setId(id);
        update.setStatus(BorrowStatus.RETURNING.name());
        borrowOrderMapper.updateById(update);
        log.info("提交归还申请 {}", order.getOrderNo());
    }

    /** 管理员验收通过：RETURNING -> RETURNED，设备回到可借 */
    @Transactional
    public void acceptReturn(Long id) {
        BorrowOrder order = requireOrder(id);
        transfer(order, BorrowStatus.RETURNED);

        BorrowOrder update = new BorrowOrder();
        update.setId(id);
        update.setStatus(BorrowStatus.RETURNED.name());
        update.setReturnAt(LocalDateTime.now());
        borrowOrderMapper.updateById(update);

        updateDeviceStatus(order.getDeviceId(), DeviceStatus.AVAILABLE);
        log.info("归还验收通过 {}", order.getOrderNo());
    }

    /** 管理员验收不通过：RETURNING -> BORROWED，设备仍在借用中，学生继续保管 */
    @Transactional
    public void rejectReturn(Long id) {
        BorrowOrder order = requireOrder(id);
        transfer(order, BorrowStatus.BORROWED);

        BorrowOrder update = new BorrowOrder();
        update.setId(id);
        update.setStatus(BorrowStatus.BORROWED.name());
        borrowOrderMapper.updateById(update);
        log.info("归还验收不通过，退回借用中 {}", order.getOrderNo());
    }

    /**
     * 续借：已借出且尚未逾期的单据可以顺延应归还时间。
     * 只允许本人操作，每张单最多续借 {@value #MAX_RENEW_TIMES} 次，每次顺延 {@value #RENEW_DAYS} 天。
     * 逾期单不允许续借，必须先归还；状态机因此保持不变（仍是 BORROWED）。
     */
    @Transactional
    public BorrowVO renew(Long id) {
        BorrowOrder order = requireOrder(id);
        if (!Objects.equals(order.getUserId(), SecurityUtils.currentUserId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只能续借自己的借用单");
        }
        if (!BorrowStatus.BORROWED.name().equals(order.getStatus())) {
            throw new BusinessException(ErrorCode.BUSINESS_ERROR,
                    "当前状态为 " + order.getStatus() + "，只有已借出的单据可以续借");
        }
        if (order.getDueAt() == null) {
            throw new BusinessException(ErrorCode.BUSINESS_ERROR, "借用单缺少应归还时间，无法续借");
        }
        if (order.getDueAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException(ErrorCode.BUSINESS_ERROR, "单据已逾期，不能续借，请先归还");
        }

        int renewCount = order.getRenewCount() == null ? 0 : order.getRenewCount();
        if (renewCount >= MAX_RENEW_TIMES) {
            throw new BusinessException(ErrorCode.BUSINESS_ERROR, "每张借用单最多续借 " + MAX_RENEW_TIMES + " 次");
        }

        BorrowOrder update = new BorrowOrder();
        update.setId(id);
        update.setRenewCount(renewCount + 1);
        update.setDueAt(order.getDueAt().plusDays(RENEW_DAYS));
        borrowOrderMapper.updateById(update);

        order.setRenewCount(update.getRenewCount());
        order.setDueAt(update.getDueAt());
        log.info("续借借用单 {} 第 {} 次，应归还时间顺延至 {}", order.getOrderNo(), renewCount + 1, update.getDueAt());
        return toVO(order);
    }

    /**
     * 逾期标记：把已借出且超过应归还时间的单据改成 OVERDUE。
     * 由 BorrowOverdueTask 定时调用，也可以手动触发（便于联调和补数据）。
     *
     * @return 本次被标记为逾期的单据数量
     */
    @Transactional
    public int markOverdue() {
        List<BorrowOrder> overdueOrders = borrowOrderMapper.selectList(new LambdaQueryWrapper<BorrowOrder>()
                .eq(BorrowOrder::getStatus, BorrowStatus.BORROWED.name())
                .isNotNull(BorrowOrder::getDueAt)
                .lt(BorrowOrder::getDueAt, LocalDateTime.now()));
        if (overdueOrders.isEmpty()) {
            return 0;
        }

        for (BorrowOrder order : overdueOrders) {
            BorrowOrder update = new BorrowOrder();
            update.setId(order.getId());
            update.setStatus(BorrowStatus.OVERDUE.name());
            borrowOrderMapper.updateById(update);
        }
        log.info("逾期标记：{} 条借用单已置为 OVERDUE", overdueOrders.size());
        return overdueOrders.size();
    }

    /** 撤销：只有申请人自己，且只能在待审批/已通过时撤销 */
    @Transactional
    public void cancel(Long id) {
        BorrowOrder order = requireOrder(id);
        if (!Objects.equals(order.getUserId(), SecurityUtils.currentUserId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只能撤销自己的借用单");
        }
        transfer(order, BorrowStatus.CANCELLED);

        BorrowOrder update = new BorrowOrder();
        update.setId(id);
        update.setStatus(BorrowStatus.CANCELLED.name());
        borrowOrderMapper.updateById(update);

        updateDeviceStatus(order.getDeviceId(), DeviceStatus.AVAILABLE);
        log.info("撤销借用单 {}", order.getOrderNo());
    }

    /** 状态机校验：非法跳转统一在这里拦下 */
    private void transfer(BorrowOrder order, BorrowStatus target) {
        BorrowStatus current = BorrowStatus.valueOf(order.getStatus());
        if (!current.canTransferTo(target)) {
            throw new BusinessException(ErrorCode.BUSINESS_ERROR,
                    "当前状态为 " + current + "，不能变更为 " + target);
        }
    }

    private void updateDeviceStatus(Long deviceId, DeviceStatus status) {
        Device update = new Device();
        update.setId(deviceId);
        update.setStatus(status.name());
        deviceMapper.updateById(update);
    }

    private BorrowOrder requireOrder(Long id) {
        BorrowOrder order = borrowOrderMapper.selectById(id);
        if (order == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "借用单不存在");
        }
        return order;
    }

    private Device requireDevice(Long id) {
        Device device = deviceMapper.selectById(id);
        if (device == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "设备不存在");
        }
        return device;
    }

    private String generateOrderNo() {
        return "BO" + LocalDateTime.now().format(NO_FORMAT) + ThreadLocalRandom.current().nextInt(1000, 10000);
    }

    private PageResult<BorrowVO> toPage(long page, long size, LambdaQueryWrapper<BorrowOrder> wrapper) {
        long current = PageQuery.page(page);
        long pageSize = PageQuery.size(size);
        Page<BorrowOrder> result = borrowOrderMapper.selectPage(new Page<>(current, pageSize), wrapper);
        Map<Long, Device> devices = loadDevices(result.getRecords());
        Map<Long, SysUser> users = loadUsers(result.getRecords());
        List<BorrowVO> records = result.getRecords().stream()
                .map(order -> toVO(order, devices.get(order.getDeviceId()), users.get(order.getUserId())))
                .toList();
        return PageResult.of(result.getTotal(), current, pageSize, records);
    }

    private BorrowVO toVO(BorrowOrder order) {
        return toVO(order, deviceMapper.selectById(order.getDeviceId()), userMapper.selectById(order.getUserId()));
    }

    private BorrowVO toVO(BorrowOrder order, Device device, SysUser user) {
        return new BorrowVO(order.getId(), order.getOrderNo(), order.getDeviceId(),
                device == null ? null : device.getName(),
                device == null ? null : device.getAssetNo(),
                order.getUserId(), user == null ? null : user.getRealName(),
                order.getPurpose(), order.getStatus(), order.getApproveBy(), order.getApproveAt(),
                order.getRejectReason(), order.getDueAt(), order.getReturnAt(), order.getRenewCount(),
                order.getCreatedAt());
    }

    private Map<Long, Device> loadDevices(List<BorrowOrder> orders) {
        List<Long> ids = orders.stream().map(BorrowOrder::getDeviceId).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return deviceMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(Device::getId, d -> d, (a, b) -> a));
    }

    private Map<Long, SysUser> loadUsers(List<BorrowOrder> orders) {
        List<Long> ids = orders.stream().map(BorrowOrder::getUserId).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return userMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(SysUser::getId, u -> u, (a, b) -> a));
    }
}
