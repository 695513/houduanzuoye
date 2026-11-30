package com.lab.module.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lab.common.BusinessException;
import com.lab.common.ErrorCode;
import com.lab.module.auth.dto.LoginRequest;
import com.lab.module.auth.dto.LoginResponse;
import com.lab.module.auth.dto.RegisterRequest;
import com.lab.module.auth.dto.UserInfoVO;
import com.lab.module.system.entity.SysRole;
import com.lab.module.system.entity.SysUser;
import com.lab.module.system.mapper.SysPermissionMapper;
import com.lab.module.system.mapper.SysRoleMapper;
import com.lab.module.system.mapper.SysUserMapper;
import com.lab.module.system.mapper.SysUserRoleMapper;
import com.lab.security.JwtTokenProvider;
import com.lab.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 认证业务：注册、登录、退出、当前用户。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    /** 至少 6 位，且同时包含字母和数字 */
    private static final Pattern PASSWORD_RULE = Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d).{6,32}$");
    private static final String DEFAULT_ROLE_CODE = "STUDENT";
    /** 登录失败统一文案：不区分「用户不存在」和「密码错误」，避免账号枚举 */
    private static final String LOGIN_FAILED_MESSAGE = "用户名或密码错误";

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysPermissionMapper permissionMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    @Transactional
    public Long register(RegisterRequest request) {
        if (!PASSWORD_RULE.matcher(request.password()).matches()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "密码至少 6 位，且必须同时包含字母和数字");
        }

        String username = request.username().trim();
        if (userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username)) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "该用户名已被注册");
        }
        if (request.email() != null && !request.email().isBlank()
                && userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getEmail, request.email())) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "该邮箱已被注册");
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRealName(request.realName());
        user.setEmail(request.email());
        user.setPhone(request.phone());
        user.setStatus(1);
        user.setTokenVersion(0);
        userMapper.insert(user);

        // 新用户默认最低权限：学生
        SysRole defaultRole = roleMapper.selectOne(
                new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, DEFAULT_ROLE_CODE));
        if (defaultRole == null) {
            throw new BusinessException(ErrorCode.SERVER_ERROR, "默认角色未初始化，请检查 data.sql");
        }
        userRoleMapper.insertUserRole(user.getId(), defaultRole.getId());

        log.info("新用户注册成功 id={} username={}", user.getId(), username);
        return user.getId();
    }

    public LoginResponse login(LoginRequest request) {
        SysUser user = userMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, request.username().trim()));

        boolean failed = user == null
                || !passwordEncoder.matches(request.password(), user.getPassword())
                || !Objects.equals(user.getStatus(), 1);
        if (failed) {
            log.warn("登录失败 username={}", request.username());
            throw new BusinessException(ErrorCode.UNAUTHORIZED, LOGIN_FAILED_MESSAGE);
        }

        String token = jwtTokenProvider.generate(user.getId(), user.getTokenVersion());
        return new LoginResponse(token, "Bearer", jwtTokenProvider.getExpireSeconds(), buildUserInfo(user));
    }

    /** 服务端退出：token_version + 1，该用户所有已签发 token 立即失效 */
    public void logout() {
        Long userId = SecurityUtils.currentUserId();
        userMapper.bumpTokenVersion(userId);
        log.info("用户退出登录 userId={}", userId);
    }

    public UserInfoVO me() {
        Long userId = SecurityUtils.currentUserId();
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "用户不存在或已被删除");
        }
        return buildUserInfo(user);
    }

    private UserInfoVO buildUserInfo(SysUser user) {
        List<String> roles = roleMapper.selectRoleCodesByUserId(user.getId());
        Set<String> permissions = new LinkedHashSet<>(permissionMapper.selectPermCodesByUserId(user.getId()));
        return new UserInfoVO(user.getId(), user.getUsername(), user.getRealName(), user.getEmail(), roles, permissions);
    }
}
