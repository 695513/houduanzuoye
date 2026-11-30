package com.lab.module.repair.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("repair_ticket")
public class RepairTicket {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String ticketNo;
    private Long deviceId;
    private Long reporterId;
    private Long assigneeId;
    private String faultDesc;
    private String status;
    private LocalDateTime assignedAt;
    private LocalDateTime fixedAt;
    private LocalDateTime closedAt;
    private String repairResult;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
