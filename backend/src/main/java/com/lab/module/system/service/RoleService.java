package com.lab.module.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lab.common.BusinessException;
import com.lab.common.ErrorCode;
import com.lab.module.system.dto.RoleCreateRequest;
import com.lab.module.system.dto.RoleUpdateRequest;
import com.lab.module.system.dto.RoleVO;
import com.lab.module.system.entity.SysPermission;
import com.lab.module.system.entity.SysRole;
import com.lab.module.system.entity.SysRolePermission;
import com.lab.module.system.entity.SysUserRole;
import com.lab.module.system.entity.SysUserRole;
import com.lab.module.system.mapper.SysPermissionMapper;
import com.lab.module.system.mapper.SysRoleMapper;
import com.lab.module.system.mapper.SysRolePermissionMapper;
import com.lab.module.system.mapper.SysUserRoleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 角色与权限：改角色权限后不需要重启，也不需要重新登录——
 * 因为 JwtAuthenticationFilter 每次都从这三张表现取权限。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RoleService {

    /** 内置角色不允许删除，避免把系统搞成没人能管 */
    private static final Set<String> BUILT_IN_ROLES = Set.of("SUPER_ADMIN", "LAB_ADMIN", "REPAIRER", "STUDENT");

    private final SysRoleMapper roleMapper;
    private final SysPermissionMapper permissionMapper;
    private final SysRolePermissionMapper rolePermissionMapper;
    private final SysUserRoleMapper userRoleMapper;

    /**
     * 角色列表。
     * 原先每个角色分别查「权限 id」「权限码」「用户数」三次，4 个内置角色就是 1 + 12 条查询。
     * 改成三次批量查询后在内存里拼装：一次角色-权限关系、一次权限码、一次用户数。
     */
    public List<RoleVO> list() {
        List<SysRole> roles = roleMapper.selectList(
                new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getSortOrder));
        if (roles.isEmpty()) {
            return List.of();
        }
        List<Long> roleIds = roles.stream().map(SysRole::getId).toList();

        Map<Long, List<Long>> permIdsByRole = rolePermissionMapper.selectList(
                        new LambdaQueryWrapper<SysRolePermission>().in(SysRolePermission::getRoleId, roleIds))
                .stream()
                .collect(Collectors.groupingBy(SysRolePermission::getRoleId,
                        Collectors.mapping(SysRolePermission::getPermId, Collectors.toList())));

        List<Long> allPermIds = permIdsByRole.values().stream()
                .flatMap(List::stream).distinct().toList();
        Map<Long, String> permCodeById = allPermIds.isEmpty() ? Map.of()
                : permissionMapper.selectBatchIds(allPermIds).stream()
                .collect(Collectors.toMap(SysPermission::getId, SysPermission::getPermCode, (a, b) -> a));

        Map<Long, Integer> userCountByRole = userRoleMapper.selectList(
                        new LambdaQueryWrapper<SysUserRole>().in(SysUserRole::getRoleId, roleIds))
                .stream()
                .collect(Collectors.groupingBy(SysUserRole::getRoleId, Collectors.summingInt(ur -> 1)));

        return roles.stream().map(role -> {
            List<Long> permIds = permIdsByRole.getOrDefault(role.getId(), List.of())
                    .stream().sorted().toList();
            List<String> permCodes = permIds.stream()
                    .map(permCodeById::get).filter(Objects::nonNull).toList();
            return new RoleVO(role.getId(), role.getRoleCode(), role.getRoleName(), role.getDescription(),
                    permIds, permCodes, userCountByRole.getOrDefault(role.getId(), 0));
        }).toList();
    }

    public Long create(RoleCreateRequest request) {
        if (roleMapper.selectCount(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, request.roleCode())) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "该角色编码已存在");
        }
        SysRole role = new SysRole();
        role.setRoleCode(request.roleCode());
        role.setRoleName(request.roleName());
        role.setDescription(request.description());
        role.setSortOrder(99);
        roleMapper.insert(role);
        log.info("新增角色 id={} code={}", role.getId(), role.getRoleCode());
        return role.getId();
    }

    public void update(Long id, RoleUpdateRequest request) {
        requireRole(id);
        SysRole update = new SysRole();
        update.setId(id);
        update.setRoleName(request.roleName());
        update.setDescription(request.description());
        roleMapper.updateById(update);
    }

    @Transactional
    public void delete(Long id) {
        SysRole role = requireRole(id);
        if (BUILT_IN_ROLES.contains(role.getRoleCode())) {
            throw new BusinessException(ErrorCode.BUSINESS_ERROR, "内置角色不能删除");
        }
        long userCount = userRoleMapper.selectCount(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getRoleId, id));
        if (userCount > 0) {
            throw new BusinessException(ErrorCode.BUSINESS_ERROR, "该角色下还有 " + userCount + " 个用户，不能删除");
        }
        rolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>()
                .eq(SysRolePermission::getRoleId, id));
        roleMapper.deleteById(id);
        log.info("删除角色 id={} code={}", id, role.getRoleCode());
    }

    /** 覆盖式分配权限 */
    @Transactional
    public void assignPermissions(Long id, List<Long> permIds) {
        SysRole role = requireRole(id);
        if (permIds == null) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "权限列表不能为空");
        }
        if (!permIds.isEmpty()) {
            // 去重后再比：传 [1,1] 时 selectCount 只会数到 1 条，直接用 size() 比会误报"存在不存在的权限 id"
            List<Long> distinctIds = permIds.stream().distinct().toList();
            long count = permissionMapper.selectCount(new LambdaQueryWrapper<SysPermission>()
                    .in(SysPermission::getId, distinctIds));
            if (count != distinctIds.size()) {
                throw new BusinessException(ErrorCode.PARAM_ERROR, "存在不存在的权限 id");
            }
        }
        rolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>()
                .eq(SysRolePermission::getRoleId, id));
        permIds.stream().distinct().forEach(permId -> rolePermissionMapper.insertRolePermission(id, permId));
        log.info("角色 {} 权限更新为 {}", role.getRoleCode(), permIds);
    }

    private SysRole requireRole(Long id) {
        SysRole role = roleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "角色不存在");
        }
        return role;
    }
}
