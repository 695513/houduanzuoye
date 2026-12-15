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

    /** 幂等键允许的最大长度（与 borrow_order.request_id 列宽一致） */
    private static final int MAX_REQUEST_ID_LENGTH = 64;

    /**
     * 提交借用（不带幂等键的旧调用方式，保留给已有测试与内部调用）。
     */
    @Transactional
    public Long create(BorrowCreateRequest request) {
        return create(request, null);
    }

    /**
     * 提交借用（并发安全版）：
     * 1. 带 Idempotency-Key 时先查已有单据，重复提交直接返回原单号（幂等）；
     * 2. 设备状态用「AVAILABLE -> BORROWED」原子条件更新（CAS），并发下只有一个请求能成功，
     *    从根上避免同一台设备被超额借出；
     * 3. 落库失败（唯一键冲突）抛 409，事务回滚时设备状态一并回滚。
     */
    @Transactional
    public Long create(BorrowCreateRequest request, String idempotencyKey) {
        String requestId = normalizeRequestId(idempotencyKey);
        if (requestId != null) {
            BorrowOrder existing = borrowOrderMapper.selectOne(new LambdaQueryWrapper<BorrowOrder>()
                    .eq(BorrowOrder::getRequestId, requestId));
            if (existing != null) {
                if (!Objects.equals(existing.getDeviceId(), request.deviceId())) {
                    throw new BusinessException(ErrorCode.CONFLICT, "Idempotency-Key 已被其他借用申请使用");
                }
                log.info("幂等命中：key={} 返回已有借用单 {}", requestId, existing.getId());
                return existing.getId();
            }
        }

        Device device = requireDevice(request.deviceId());
        if (!DeviceStatus.AVAILABLE.name().equals(device.getStatus())) {
            throw new BusinessException(ErrorCode.BUSINESS_ERROR, "该设备当前不可借（状态：" + device.getStatus() + "）");
        }

        // CAS：数据库行级条件更新，并发时只有一个事务能拿到 changed == 1
        int changed = deviceMapper.updateStatusIfOld(device.getId(),
                DeviceStatus.AVAILABLE.name(), DeviceStatus.BORROWED.name());
        if (changed == 0) {
            throw new BusinessException(ErrorCode.BUSINESS_ERROR, "该设备已被其他申请占用，请刷新后重试");
        }

        int days = request.borrowDays() == null ? 7 : request.borrowDays();
        BorrowOrder order = new BorrowOrder();
        order.setOrderNo(generateOrderNo());
        order.setDeviceId(device.getId());
        order.setUserId(SecurityUtils.currentUserId());
        order.setPurpose(request.purpose());
        order.setStatus(BorrowStatus.PENDING.name());
        order.setDueAt(LocalDateTime.now().plusDays(days));
        order.setRequestId(requestId);
        try {
            borrowOrderMapper.insert(order);
        } catch (org.springframework.dao.DuplicateKeyException e) {
            log.warn("借用单唯一键冲突：requestId={} orderNo={}", requestId, order.getOrderNo());
            throw new BusinessException(ErrorCode.CONFLICT, "存在并发重复提交，请刷新后重试");
        }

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
        commitTransfer(order, update);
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
        commitTransfer(order, update);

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
        commitTransfer(order, update);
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
        commitTransfer(order, update);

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
        commitTransfer(order, update);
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
        commitTransfer(order, update);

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
        commitTransfer(order, update);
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
        commitTransfer(order, update);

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

        int updated = 0;
        for (BorrowOrder order : overdueOrders) {
            BorrowOrder update = new BorrowOrder();
            update.setId(order.getId());
            update.setStatus(BorrowStatus.OVERDUE.name());
            if (borrowOrderMapper.updateByIdAndStatus(update, BorrowStatus.BORROWED.name()) > 0) {
                updated++;
            }
        }
        log.info("逾期标记：{} 条借用单已置为 OVERDUE", updated);
        return updated;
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
        commitTransfer(order, update);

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

    /**
     * 状态机 CAS 落库：带旧状态条件更新，更新 0 行说明单据已被其他并发请求改动，返回 409。
     */
    private void commitTransfer(BorrowOrder order, BorrowOrder update) {
        int rows = borrowOrderMapper.updateByIdAndStatus(update, order.getStatus());
        if (rows == 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "单据状态已被其他操作变更，请刷新后重试");
        }
    }

    private String normalizeRequestId(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return null;
        }
        String trimmed = idempotencyKey.trim();
        if (trimmed.length() > MAX_REQUEST_ID_LENGTH) {
            throw new BusinessException(ErrorCode.PARAM_ERROR,
                    "Idempotency-Key 长度不能超过 " + MAX_REQUEST_ID_LENGTH + " 个字符");
        }
        return trimmed;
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
