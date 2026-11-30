package com.lab.module.repair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.common.BusinessException;
import com.lab.common.ErrorCode;
import com.lab.common.PageQuery;
import com.lab.common.PageResult;
import com.lab.module.device.entity.Device;
import com.lab.module.device.entity.DeviceStatus;
import com.lab.module.device.mapper.DeviceMapper;
import com.lab.module.repair.dto.RepairCreateRequest;
import com.lab.module.repair.dto.RepairVO;
import com.lab.module.repair.entity.RepairStatus;
import com.lab.module.repair.entity.RepairTicket;
import com.lab.module.repair.mapper.RepairTicketMapper;
import com.lab.module.system.entity.SysUser;
import com.lab.module.system.mapper.SysRoleMapper;
import com.lab.module.system.mapper.SysUserMapper;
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
public class RepairService {

    private static final DateTimeFormatter NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    /** 派单时校验被指派人必须具备的角色编码 */
    private static final String REPAIRER_ROLE = "REPAIRER";

    private final RepairTicketMapper repairTicketMapper;
    private final DeviceMapper deviceMapper;
    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;

    /** 报修：设备置为维修中，工单进入待派单 */
    @Transactional
    public Long create(RepairCreateRequest request) {
        Device device = deviceMapper.selectById(request.deviceId());
        if (device == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "设备不存在");
        }
        if (DeviceStatus.SCRAPPED.name().equals(device.getStatus())) {
            throw new BusinessException(ErrorCode.BUSINESS_ERROR, "已报废的设备不能报修");
        }
        // 设备正在别人手上时不能报修：报修会把设备状态改成维修中，后续归还又会把它改回可借，
        // 两边的状态写入互相覆盖，借用单与设备就对不上了。先让对方归还，再报修。
        if (DeviceStatus.BORROWED.name().equals(device.getStatus())) {
            throw new BusinessException(ErrorCode.BUSINESS_ERROR, "该设备已借出，需先归还后才能报修");
        }
        long openTickets = repairTicketMapper.selectCount(new LambdaQueryWrapper<RepairTicket>()
                .eq(RepairTicket::getDeviceId, device.getId())
                .in(RepairTicket::getStatus, RepairStatus.REPORTED.name(), RepairStatus.ASSIGNED.name()));
        if (openTickets > 0) {
            throw new BusinessException(ErrorCode.BUSINESS_ERROR, "该设备已有未完成的维修工单");
        }

        RepairTicket ticket = new RepairTicket();
        ticket.setTicketNo(generateTicketNo());
        ticket.setDeviceId(device.getId());
        ticket.setReporterId(SecurityUtils.currentUserId());
        ticket.setFaultDesc(request.faultDesc());
        ticket.setStatus(RepairStatus.REPORTED.name());
        repairTicketMapper.insert(ticket);

        updateDeviceStatus(device.getId(), DeviceStatus.REPAIRING);
        log.info("提交维修工单 {} 设备={}", ticket.getTicketNo(), device.getAssetNo());
        return ticket.getId();
    }

    public PageResult<RepairVO> mine(long page, long size) {
        return toPage(page, size, new LambdaQueryWrapper<RepairTicket>()
                .eq(RepairTicket::getReporterId, SecurityUtils.currentUserId())
                .orderByDesc(RepairTicket::getId));
    }

    public PageResult<RepairVO> pageAll(long page, long size, String status, boolean onlyMine) {
        LambdaQueryWrapper<RepairTicket> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            wrapper.eq(RepairTicket::getStatus, status);
        }
        // 维修员勾"只看我的"时，按派给我的工单过滤
        if (onlyMine) {
            wrapper.eq(RepairTicket::getAssigneeId, SecurityUtils.currentUserId());
        }
        wrapper.orderByDesc(RepairTicket::getId);
        return toPage(page, size, wrapper);
    }

    /** 派单：REPORTED -> ASSIGNED */
    @Transactional
    public void assign(Long id, Long assigneeId) {
        RepairTicket ticket = requireTicket(id);
        transfer(ticket, RepairStatus.ASSIGNED);
        SysUser assignee = userMapper.selectById(assigneeId);
        if (assignee == null) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "维修员不存在");
        }
        // 只校验"用户存在"是不够的：把工单派给一个学生，对方既没有 repair:handle 权限，
        // 工单也会卡在 ASSIGNED 无法推进。这里要求被指派人真的带维修员角色。
        if (!roleMapper.selectRoleCodesByUserId(assigneeId).contains(REPAIRER_ROLE)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "该用户不是维修员，不能派单");
        }

        RepairTicket update = new RepairTicket();
        update.setId(id);
        update.setStatus(RepairStatus.ASSIGNED.name());
        update.setAssigneeId(assigneeId);
        update.setAssignedAt(LocalDateTime.now());
        repairTicketMapper.updateById(update);
        log.info("工单 {} 派给 {}", ticket.getTicketNo(), assignee.getUsername());
    }

    /** 完成维修：ASSIGNED -> FIXED，只有派给的维修员本人能操作 */
    @Transactional
    public void complete(Long id, String repairResult) {
        RepairTicket ticket = requireTicket(id);
        transfer(ticket, RepairStatus.FIXED);
        if (!Objects.equals(ticket.getAssigneeId(), SecurityUtils.currentUserId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "只能完成派给自己的工单");
        }

        RepairTicket update = new RepairTicket();
        update.setId(id);
        update.setStatus(RepairStatus.FIXED.name());
        update.setRepairResult(repairResult);
        update.setFixedAt(LocalDateTime.now());
        repairTicketMapper.updateById(update);
        log.info("工单 {} 维修完成", ticket.getTicketNo());
    }

    /** 验收关闭：FIXED -> CLOSED，设备恢复可借 */
    @Transactional
    public void close(Long id) {
        RepairTicket ticket = requireTicket(id);
        transfer(ticket, RepairStatus.CLOSED);

        RepairTicket update = new RepairTicket();
        update.setId(id);
        update.setStatus(RepairStatus.CLOSED.name());
        update.setClosedAt(LocalDateTime.now());
        repairTicketMapper.updateById(update);

        updateDeviceStatus(ticket.getDeviceId(), DeviceStatus.AVAILABLE);
        log.info("工单 {} 验收关闭", ticket.getTicketNo());
    }

    private void transfer(RepairTicket ticket, RepairStatus target) {
        RepairStatus current = RepairStatus.valueOf(ticket.getStatus());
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

    private RepairTicket requireTicket(Long id) {
        RepairTicket ticket = repairTicketMapper.selectById(id);
        if (ticket == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "维修工单不存在");
        }
        return ticket;
    }

    private String generateTicketNo() {
        return "RP" + LocalDateTime.now().format(NO_FORMAT) + ThreadLocalRandom.current().nextInt(1000, 10000);
    }

    private PageResult<RepairVO> toPage(long page, long size, LambdaQueryWrapper<RepairTicket> wrapper) {
        long current = PageQuery.page(page);
        long pageSize = PageQuery.size(size);
        Page<RepairTicket> result = repairTicketMapper.selectPage(new Page<>(current, pageSize), wrapper);
        Map<Long, Device> devices = loadDevices(result.getRecords());
        Map<Long, SysUser> users = loadUsers(result.getRecords());
        List<RepairVO> records = result.getRecords().stream()
                .map(t -> toVO(t, devices.get(t.getDeviceId()),
                        users.get(t.getReporterId()), t.getAssigneeId() == null ? null : users.get(t.getAssigneeId())))
                .toList();
        return PageResult.of(result.getTotal(), current, pageSize, records);
    }

    private RepairVO toVO(RepairTicket ticket, Device device, SysUser reporter, SysUser assignee) {
        return new RepairVO(ticket.getId(), ticket.getTicketNo(), ticket.getDeviceId(),
                device == null ? null : device.getName(),
                device == null ? null : device.getAssetNo(),
                ticket.getReporterId(), reporter == null ? null : reporter.getRealName(),
                ticket.getAssigneeId(), assignee == null ? null : assignee.getRealName(),
                ticket.getFaultDesc(), ticket.getStatus(), ticket.getAssignedAt(), ticket.getFixedAt(),
                ticket.getClosedAt(), ticket.getRepairResult(), ticket.getCreatedAt());
    }

    private Map<Long, Device> loadDevices(List<RepairTicket> tickets) {
        List<Long> ids = tickets.stream().map(RepairTicket::getDeviceId).distinct().toList();
        return ids.isEmpty() ? Map.of()
                : deviceMapper.selectBatchIds(ids).stream().collect(Collectors.toMap(Device::getId, d -> d, (a, b) -> a));
    }

    private Map<Long, SysUser> loadUsers(List<RepairTicket> tickets) {
        List<Long> ids = tickets.stream()
                .flatMap(t -> java.util.stream.Stream.of(t.getReporterId(), t.getAssigneeId()))
                .filter(Objects::nonNull).distinct().toList();
        return ids.isEmpty() ? Map.of()
                : userMapper.selectBatchIds(ids).stream().collect(Collectors.toMap(SysUser::getId, u -> u, (a, b) -> a));
    }
}
