package com.lab.module.system.service;

import com.lab.module.system.entity.SysPermission;
import com.lab.module.system.mapper.SysPermissionMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PermissionServiceTest {

    @Mock
    private SysPermissionMapper permissionMapper;

    @InjectMocks
    private PermissionService permissionService;

    @Test
    @DisplayName("权限列表：返回权限码与类型")
    void list_returnsPermissions() {
        SysPermission p = new SysPermission();
        p.setId(9L);
        p.setPermCode("borrow:create");
        p.setPermName("提交借用");
        p.setPermType("API");
        when(permissionMapper.selectList(any())).thenReturn(List.of(p));

        var list = permissionService.list();

        assertEquals(1, list.size());
        assertEquals("borrow:create", list.get(0).permCode());
        assertEquals("API", list.get(0).permType());
    }
}
