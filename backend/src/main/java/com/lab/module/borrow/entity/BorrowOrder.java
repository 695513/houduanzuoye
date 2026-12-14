package com.lab.module.borrow.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("borrow_order")
public class BorrowOrder {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private Long deviceId;
    private Long userId;
    private String purpose;
    private String status;
    private Long approveBy;
    private LocalDateTime approveAt;
    private String rejectReason;
    private LocalDateTime dueAt;
    private LocalDateTime returnAt;
    private Integer renewCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
