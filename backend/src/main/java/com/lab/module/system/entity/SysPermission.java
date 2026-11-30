package com.lab.module.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_permission")
public class SysPermission {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 权限码，如 borrow:approve */
    private String permCode;
    private String permName;
    /** API / MENU / BUTTON */
    private String permType;
    private Long parentId;
    private Integer sortOrder;

    private LocalDateTime createdAt;
}
