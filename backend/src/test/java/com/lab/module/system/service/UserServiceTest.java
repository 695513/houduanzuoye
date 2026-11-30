package com.lab.module.system.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.common.BusinessException;
import com.lab.common.ErrorCode;
import com.lab.module.system.dto.UserCreateRequest;
import com.lab.module.system.entity.SysRole;
import com.lab.module.system.entity.SysUser;
import com.lab.module.system.entity.SysUserRole;
import com.lab.module.system.mapper.SysRoleMapper;
import com.lab.module.system.mapper.SysUserMapper;
import com.lab.module.system.mapper.SysUserRoleMapper;
import com.lab.security.LoginUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private SysUserMapper userMapper;
    @Mock
    private SysRoleMapper roleMapper;
    @Mock
    private SysUserRoleMapper userRoleMapper;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @BeforeEach
    void setUp() {
        LoginUser admin = new LoginUser(1L, "admin", "系统管理员", 0,
                List.of("SUPER_ADMIN"), Set.of("user:create"));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(admin, null, List.of()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("新增用户：用户名重复返回 409")
    void create_duplicateUsername() {
        when(userMapper.selectCount(any())).thenReturn(1L);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> userService.create(new UserCreateRequest("student", "Abc123", null, null, null, null)));

        assertEquals(ErrorCode.CONFLICT, ex.getErrorCode());
        verify(userMapper, never()).insert(any(SysUser.class));
    }

    @Test
    @DisplayName("新增用户：密码不合规时先被拦下，不写库")
    void create_weakPassword() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> userService.create(new UserCreateRequest("newuser", "abcdef", null, null, null, null)));

        assertEquals(ErrorCode.PARAM_ERROR, ex.getErrorCode());
        verify(userMapper, never()).insert(any(SysUser.class));
    }

    @Test
    @DisplayName("删除用户：不能删除当前登录的账号")
    void delete_self() {
        BusinessException ex = assertThrows(BusinessException.class, () -> userService.delete(1L));

        assertEquals(ErrorCode.BUSINESS_ERROR, ex.getErrorCode());
        verify(userMapper, never()).deleteById(1L);
    }

    @Test
    @DisplayName("禁用用户：token_version 自增，让在线会话立即失效")
    void updateStatus_disable() {
        SysUser user = new SysUser();
        user.setId(5L);
        user.setUsername("student2");
        user.setStatus(1);
        when(userMapper.selectById(5L)).thenReturn(user);

        userService.updateStatus(5L, 0);

        verify(userMapper).bumpTokenVersion(5L);
    }

    @Test
    @DisplayName("分配角色：roleIds 含重复 id 时按去重后校验，不能误报不存在")
    void assignRoles_duplicateIds() {
        SysUser user = new SysUser();
        user.setId(5L);
        when(userMapper.selectById(5L)).thenReturn(user);
        when(roleMapper.selectCount(any())).thenReturn(1L);

        userService.assignRoles(5L, List.of(1L, 1L));

        verify(userRoleMapper, times(2)).insertUserRole(5L, 1L);
        verify(userMapper).bumpTokenVersion(5L);
    }

    @Test
    @DisplayName("用户列表：一页用户的角色批量取回，不再逐个用户查一次")
    void page_loadsRolesInBatch() {
        SysUser first = user(5L, "student");
        SysUser second = user(6L, "student2");
        Page<SysUser> page = new Page<>(1, 10);
        page.setRecords(List.of(first, second));
        page.setTotal(2);
        when(userMapper.selectPage(any(), any())).thenReturn(page);
        when(userRoleMapper.selectList(any())).thenReturn(List.of(link(5L, 1L), link(6L, 1L)));
        when(roleMapper.selectBatchIds(any())).thenReturn(List.of(role(1L, "STUDENT", 3)));

        var result = userService.page(1, 10, null, null);

        assertEquals(2, result.records().size());
        assertEquals(List.of("STUDENT"), result.records().get(0).roles());
        assertEquals(List.of("STUDENT"), result.records().get(1).roles());
        verify(roleMapper, never()).selectRoleCodesByUserId(any());
    }

    @Test
    @DisplayName("用户列表：本页无数据时不去查角色表")
    void page_emptyDoesNotQueryRoles() {
        Page<SysUser> page = new Page<>(1, 10);
        page.setRecords(List.of());
        page.setTotal(0);
        when(userMapper.selectPage(any(), any())).thenReturn(page);

        var result = userService.page(1, 10, null, null);

        assertEquals(0, result.records().size());
        verify(userRoleMapper, never()).selectList(any());
    }

    @Test
    @DisplayName("删除用户：不能删除最后一个可用的超级管理员")
    void delete_lastSuperAdmin() {
        when(userMapper.selectById(2L)).thenReturn(user(2L, "admin2"));
        when(roleMapper.selectRoleCodesByUserId(2L)).thenReturn(List.of("SUPER_ADMIN"));
        when(userMapper.selectByRoleCode("SUPER_ADMIN")).thenReturn(List.of(user(2L, "admin2")));

        BusinessException ex = assertThrows(BusinessException.class, () -> userService.delete(2L));

        assertEquals(ErrorCode.BUSINESS_ERROR, ex.getErrorCode());
        verify(userMapper, never()).deleteById(2L);
    }

    @Test
    @DisplayName("删除用户：还有别的超管时可以删")
    void delete_superAdminWithOthers() {
        when(userMapper.selectById(2L)).thenReturn(user(2L, "admin2"));
        when(roleMapper.selectRoleCodesByUserId(2L)).thenReturn(List.of("SUPER_ADMIN"));
        when(userMapper.selectByRoleCode("SUPER_ADMIN"))
                .thenReturn(List.of(user(1L, "admin"), user(2L, "admin2")));

        userService.delete(2L);

        verify(userMapper).deleteById(2L);
        verify(userRoleMapper).delete(any());
    }

    @Test
    @DisplayName("禁用用户：不能禁用最后一个可用的超级管理员")
    void updateStatus_disableLastSuperAdmin() {
        when(userMapper.selectById(2L)).thenReturn(user(2L, "admin2"));
        when(roleMapper.selectRoleCodesByUserId(2L)).thenReturn(List.of("SUPER_ADMIN"));
        when(userMapper.selectByRoleCode("SUPER_ADMIN")).thenReturn(List.of(user(2L, "admin2")));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> userService.updateStatus(2L, 0));

        assertEquals(ErrorCode.BUSINESS_ERROR, ex.getErrorCode());
        verify(userMapper, never()).bumpTokenVersion(2L);
    }

    @Test
    @DisplayName("禁用普通学生不受超管数量限制")
    void updateStatus_disableStudent() {
        when(userMapper.selectById(5L)).thenReturn(user(5L, "student"));
        when(roleMapper.selectRoleCodesByUserId(5L)).thenReturn(List.of("STUDENT"));

        userService.updateStatus(5L, 0);

        verify(userMapper).updateById(any(SysUser.class));
        verify(userMapper).bumpTokenVersion(5L);
        verify(userMapper, never()).selectByRoleCode(any());
    }

    private static SysUser user(Long id, String username) {
        SysUser user = new SysUser();
        user.setId(id);
        user.setUsername(username);
        user.setStatus(1);
        return user;
    }

    private static SysUserRole link(Long userId, Long roleId) {
        SysUserRole link = new SysUserRole();
        link.setUserId(userId);
        link.setRoleId(roleId);
        return link;
    }

    private static SysRole role(Long id, String code, Integer sortOrder) {
        SysRole role = new SysRole();
        role.setId(id);
        role.setRoleCode(code);
        role.setSortOrder(sortOrder);
        return role;
    }
}
