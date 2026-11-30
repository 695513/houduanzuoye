package com.lab.module.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lab.module.system.dto.PermissionVO;
import com.lab.module.system.entity.SysPermission;
import com.lab.module.system.mapper.SysPermissionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PermissionService {

    private final SysPermissionMapper permissionMapper;

    public List<PermissionVO> list() {
        return permissionMapper.selectList(new LambdaQueryWrapper<SysPermission>()
                        .orderByAsc(SysPermission::getSortOrder))
                .stream()
                .map(p -> new PermissionVO(p.getId(), p.getPermCode(), p.getPermName(), p.getPermType()))
                .toList();
    }
}
