package com.lab.module.system.service;

import com.lab.common.BusinessException;
import com.lab.common.ErrorCode;
import com.lab.module.system.entity.SysRole;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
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
}
