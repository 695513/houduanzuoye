package com.lab.module.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_user")
public class SysUser {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    /** BCrypt 密文，任何情况下都不出现在返回体里 */
    private String password;

    private String realName;
    private String email;
    private String phone;

    /** 1=启用 0=禁用 */
    private Integer status;

    /** 令牌版本号，+1 即让该用户所有已签发 token 失效 */
    private Integer tokenVersion;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
