package com.lab.module.system.service;

import com.lab.common.BusinessException;
import com.lab.common.ErrorCode;
import com.lab.module.system.dto.RoleCreateRequest;
import com.lab.module.system.dto.RoleVO;
import com.lab.module.system.entity.SysPermission;
import com.lab.module.system.entity.SysRole;
import com.lab.module.system.entity.SysRolePermission;
import com.lab.module.system.entity.SysUserRole;
import com.lab.module.system.mapper.SysPermissionMapper;
import com.lab.module.system.mapper.SysRoleMapper;
import com.lab.module.system.mapper.SysRolePermissionMapper;
import com.lab.module.system.mapper.SysUserRoleMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoleServiceTest {

    @Mock
    private SysRoleMapper roleMapper;
    @Mock
    private SysPermissionMapper permissionMapper;
    @Mock
    private SysRolePermissionMapper rolePermissionMapper;
    @Mock
    private SysUserRoleMapper userRoleMapper;

    @InjectMocks
    private RoleService roleService;

    @Test
    @DisplayName("删除角色：内置角色不允许删除")
    void delete_builtInRole() {
        SysRole role = new SysRole();
        role.setId(4L);
        role.setRoleCode("STUDENT");
        when(roleMapper.selectById(4L)).thenReturn(role);

        BusinessException ex = assertThrows(BusinessException.class, () -> roleService.delete(4L));

        assertEquals(ErrorCode.BUSINESS_ERROR, ex.getErrorCode());
        verify(roleMapper, never()).deleteById(4L);
    }

    @Test
    @DisplayName("删除角色：角色下还有用户时拒绝")
    void delete_roleInUse() {
        SysRole role = new SysRole();
        role.setId(9L);
        role.setRoleCode("TEMP_ROLE");
        when(roleMapper.selectById(9L)).thenReturn(role);
        when(userRoleMapper.selectCount(any())).thenReturn(2L);

        BusinessException ex = assertThrows(BusinessException.class, () -> roleService.delete(9L));

        assertEquals(ErrorCode.BUSINESS_ERROR, ex.getErrorCode());
    }

    @Test
    @DisplayName("分配权限：存在不存在的权限 id 时拒绝")
    void assignPermissions_unknownPerm() {
        SysRole role = new SysRole();
        role.setId(4L);
        role.setRoleCode("STUDENT");
        when(roleMapper.selectById(4L)).thenReturn(role);
        when(permissionMapper.selectCount(any())).thenReturn(0L);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> roleService.assignPermissions(4L, List.of(999L)));

        assertEquals(ErrorCode.PARAM_ERROR, ex.getErrorCode());
        verify(rolePermissionMapper, never()).insertRolePermission(any(), any());
    }

    @Test
    @DisplayName("分配权限：重复的权限 id 不算不存在，且只插一次")
    void assignPermissions_duplicateIds() {
        SysRole role = new SysRole();
        role.setId(4L);
        role.setRoleCode("STUDENT");
        when(roleMapper.selectById(4L)).thenReturn(role);
        when(permissionMapper.selectCount(any())).thenReturn(1L);

        roleService.assignPermissions(4L, List.of(7L, 7L));

        verify(rolePermissionMapper, times(1)).insertRolePermission(4L, 7L);
    }

    @Test
    @DisplayName("新增角色：角色编码重复时拒绝")
    void create_duplicateCode() {
        when(roleMapper.selectCount(any())).thenReturn(1L);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> roleService.create(new RoleCreateRequest("STUDENT", "学生", "只读")));

        assertEquals(ErrorCode.CONFLICT, ex.getErrorCode());
        verify(roleMapper, never()).insert(any(SysRole.class));
    }

    @Test
    @DisplayName("角色列表：三次批量查询拼装，不按角色逐个查")
    void list_batchesQueries() {
        SysRole admin = new SysRole();
        admin.setId(1L);
        admin.setRoleCode("SUPER_ADMIN");
        admin.setRoleName("超级管理员");
        admin.setSortOrder(1);
        SysRole student = new SysRole();
        student.setId(4L);
        student.setRoleCode("STUDENT");
        student.setRoleName("学生");
        student.setSortOrder(4);
        when(roleMapper.selectList(any())).thenReturn(List.of(admin, student));

        when(rolePermissionMapper.selectList(any())).thenReturn(List.of(
                rolePermission(1L, 10L), rolePermission(1L, 11L), rolePermission(4L, 10L)));

        SysPermission manage = new SysPermission();
        manage.setId(10L);
        manage.setPermCode("user:list");
        SysPermission borrow = new SysPermission();
        borrow.setId(11L);
        borrow.setPermCode("borrow:list");
        when(permissionMapper.selectBatchIds(any())).thenReturn(List.of(manage, borrow));

        when(userRoleMapper.selectList(any())).thenReturn(List.of(
                userRole(1L, 100L), userRole(1L, 101L), userRole(4L, 102L)));

        List<RoleVO> result = roleService.list();

        assertEquals(2, result.size());
        assertEquals(List.of(10L, 11L), result.get(0).permissionIds());
        assertEquals(List.of("user:list", "borrow:list"), result.get(0).permissionCodes());
        assertEquals(2, result.get(0).userCount());
        assertEquals(List.of(10L), result.get(1).permissionIds());
        assertEquals(List.of("user:list"), result.get(1).permissionCodes());
        assertEquals(1, result.get(1).userCount());

        // 关键：不再有"每个角色三次单条查询"的 N+1
        verify(rolePermissionMapper, never()).selectPermIdsByRoleId(any());
    }

    @Test
    @DisplayName("角色列表：没有角色时直接返回空，不发起多余查询")
    void list_empty() {
        when(roleMapper.selectList(any())).thenReturn(List.of());

        assertTrue(roleService.list().isEmpty());

        verify(rolePermissionMapper, never()).selectList(any());
        verify(permissionMapper, never()).selectBatchIds(any());
    }

    private SysRolePermission rolePermission(Long roleId, Long permId) {
        SysRolePermission rp = new SysRolePermission();
        rp.setRoleId(roleId);
        rp.setPermId(permId);
        return rp;
    }

    private SysUserRole userRole(Long roleId, Long userId) {
        SysUserRole ur = new SysUserRole();
        ur.setRoleId(roleId);
        ur.setUserId(userId);
        return ur;
    }
}
