package com.lab.module.auth.service;

import com.lab.common.BusinessException;
import com.lab.common.ErrorCode;
import com.lab.module.auth.dto.LoginRequest;
import com.lab.module.auth.dto.LoginResponse;
import com.lab.module.auth.dto.RegisterRequest;
import com.lab.module.system.entity.SysRole;
import com.lab.module.system.entity.SysUser;
import com.lab.module.system.mapper.SysPermissionMapper;
import com.lab.module.system.mapper.SysRoleMapper;
import com.lab.module.system.mapper.SysUserMapper;
import com.lab.module.system.mapper.SysUserRoleMapper;
import com.lab.security.JwtTokenProvider;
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
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 认证业务单元测试（不启动 Spring、不连数据库）。
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private SysUserMapper userMapper;
    @Mock
    private SysRoleMapper roleMapper;
    @Mock
    private SysPermissionMapper permissionMapper;
    @Mock
    private SysUserRoleMapper userRoleMapper;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @InjectMocks
    private AuthService authService;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private SysUser student() {
        SysUser user = new SysUser();
        user.setId(4L);
        user.setUsername("student");
        user.setPassword("$2a$10$encoded");
        user.setRealName("陆同学");
        user.setEmail("stu@lab.edu.cn");
        user.setStatus(1);
        user.setTokenVersion(0);
        return user;
    }

    @Test
    @DisplayName("注册成功：密码被 BCrypt 加密，默认分配 STUDENT 角色")
    void register_success() {
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(passwordEncoder.encode("abc123")).thenReturn("$2a$10$new-hash");

        SysRole role = new SysRole();
        role.setId(4L);
        role.setRoleCode("STUDENT");
        when(roleMapper.selectOne(any())).thenReturn(role);

        authService.register(new RegisterRequest("newuser", "abc123", "新同学", null, null));

        ArgumentCaptor<SysUser> captor = ArgumentCaptor.forClass(SysUser.class);
        verify(userMapper).insert(captor.capture());
        SysUser saved = captor.getValue();
        assertEquals("$2a$10$new-hash", saved.getPassword(), "入库的必须是加密后的密码");
        assertEquals(1, saved.getStatus());
        assertEquals(0, saved.getTokenVersion());
        verify(userRoleMapper).insertUserRole(any(), eq(4L));
    }

    @Test
    @DisplayName("注册失败：用户名已存在返回 409 冲突")
    void register_duplicateUsername() {
        when(userMapper.selectCount(any())).thenReturn(1L);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.register(new RegisterRequest("student", "abc123", null, null, null)));

        assertEquals(ErrorCode.CONFLICT, ex.getErrorCode());
        verify(userMapper, never()).insert(any(SysUser.class));
    }

    @Test
    @DisplayName("注册失败：密码只有数字、不含字母时被后端拒绝")
    void register_weakPassword() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.register(new RegisterRequest("newuser", "123456", null, null, null)));

        assertEquals(ErrorCode.PARAM_ERROR, ex.getErrorCode());
        verify(userMapper, never()).insert(any(SysUser.class));
    }

    @Test
    @DisplayName("登录成功：返回 token 与用户权限")
    void login_success() {
        when(userMapper.selectOne(any())).thenReturn(student());
        when(passwordEncoder.matches("Stu@123", "$2a$10$encoded")).thenReturn(true);
        when(roleMapper.selectRoleCodesByUserId(4L)).thenReturn(List.of("STUDENT"));
        when(permissionMapper.selectPermCodesByUserId(4L)).thenReturn(List.of("device:list", "borrow:create"));
        when(jwtTokenProvider.generate(4L, 0)).thenReturn("fake.jwt.token");
        when(jwtTokenProvider.getExpireSeconds()).thenReturn(7200L);

        LoginResponse response = authService.login(new LoginRequest("student", "Stu@123"));

        assertEquals("fake.jwt.token", response.token());
        assertEquals("Bearer", response.tokenType());
        assertEquals(7200L, response.expiresIn());
        assertTrue(response.user().permissions().contains("borrow:create"));
        assertEquals(List.of("STUDENT"), response.user().roles());
    }

    @Test
    @DisplayName("登录失败：密码错误与用户不存在返回同一句提示")
    void login_fail_sameMessage() {
        when(userMapper.selectOne(any())).thenReturn(student());
        when(passwordEncoder.matches("wrong", "$2a$10$encoded")).thenReturn(false);
        BusinessException wrongPassword = assertThrows(BusinessException.class,
                () -> authService.login(new LoginRequest("student", "wrong")));

        when(userMapper.selectOne(any())).thenReturn(null);
        BusinessException noSuchUser = assertThrows(BusinessException.class,
                () -> authService.login(new LoginRequest("nobody", "wrong")));

        assertEquals(ErrorCode.UNAUTHORIZED, wrongPassword.getErrorCode());
        assertEquals(ErrorCode.UNAUTHORIZED, noSuchUser.getErrorCode());
        assertEquals(wrongPassword.getMessage(), noSuchUser.getMessage(), "不能泄露用户是否存在");
    }

    @Test
    @DisplayName("登录失败：账号被禁用时不允许登录")
    void login_disabledUser() {
        SysUser disabled = student();
        disabled.setStatus(0);
        when(userMapper.selectOne(any())).thenReturn(disabled);
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.login(new LoginRequest("student", "Stu@123")));

        assertEquals(ErrorCode.UNAUTHORIZED, ex.getErrorCode());
    }

    @Test
    @DisplayName("退出登录：token_version 自增，旧 token 随之失效")
    void logout_bumpTokenVersion() {
        LoginUser loginUser = new LoginUser(4L, "student", "陆同学", 0,
                List.of("STUDENT"), Set.of("device:list"));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(loginUser, null, List.of()));

        authService.logout();

        verify(userMapper).bumpTokenVersion(4L);
    }

    @Test
    @DisplayName("获取当前用户：返回角色与权限，且不含密码")
    void me_returnsRolesAndPermissions() {
        LoginUser loginUser = new LoginUser(4L, "student", "陆同学", 0,
                List.of("STUDENT"), Set.of("device:list"));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(loginUser, null, List.of()));

        when(userMapper.selectById(4L)).thenReturn(student());
        when(roleMapper.selectRoleCodesByUserId(anyLong())).thenReturn(List.of("STUDENT"));
        when(permissionMapper.selectPermCodesByUserId(anyLong())).thenReturn(List.of("device:list"));

        var info = authService.me();

        assertNotNull(info);
        assertEquals("student", info.username());
        assertEquals(List.of("STUDENT"), info.roles());
        assertTrue(info.permissions().contains("device:list"));
    }
}
