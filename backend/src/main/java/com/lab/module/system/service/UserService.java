package com.lab.module.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.common.BusinessException;
import com.lab.common.ErrorCode;
import com.lab.common.PageQuery;
import com.lab.common.PageResult;
import com.lab.common.PasswordPolicy;
import com.lab.module.system.dto.UserCreateRequest;
import com.lab.module.system.dto.UserUpdateRequest;
import com.lab.module.system.dto.UserVO;
import com.lab.module.system.dto.RepairerVO;
import com.lab.module.system.entity.SysRole;
import com.lab.module.system.entity.SysUser;
import com.lab.module.system.entity.SysUserRole;
import com.lab.module.system.mapper.SysRoleMapper;
import com.lab.module.system.mapper.SysUserMapper;
import com.lab.module.system.mapper.SysUserRoleMapper;
import com.lab.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 用户管理：只有超级管理员有权限（权限码在 Controller 上校验）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private static final String DEFAULT_ROLE_CODE = "STUDENT";
    private static final String SUPER_ADMIN_ROLE = "SUPER_ADMIN";

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;

    public PageResult<UserVO> page(long page, long size, String keyword, Integer status) {
        long current = PageQuery.page(page);
        long pageSize = PageQuery.size(size);
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(SysUser::getUsername, keyword)
                    .or().like(SysUser::getRealName, keyword)
                    .or().like(SysUser::getEmail, keyword));
        }
        if (status != null) {
            wrapper.eq(SysUser::getStatus, status);
        }
        wrapper.orderByDesc(SysUser::getId);

        Page<SysUser> result = userMapper.selectPage(new Page<>(current, pageSize), wrapper);
        List<SysUser> users = result.getRecords();
        Map<Long, List<String>> roleCodes = loadRoleCodes(users.stream().map(SysUser::getId).toList());
        List<UserVO> records = users.stream()
                .map(user -> toVO(user, roleCodes.getOrDefault(user.getId(), List.of())))
                .toList();
        return PageResult.of(result.getTotal(), current, pageSize, records);
    }

    /**
     * 一页用户的角色一次性取回（固定 2 条 SQL）。
     * 原先 toVO 里每个用户查一次角色，一页 10 条就是 1 + 10 条查询。
     */
    private Map<Long, List<String>> loadRoleCodes(List<Long> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, List<Long>> roleIdsByUser = userRoleMapper
                .selectList(new LambdaQueryWrapper<SysUserRole>().in(SysUserRole::getUserId, userIds))
                .stream()
                .collect(Collectors.groupingBy(SysUserRole::getUserId,
                        Collectors.mapping(SysUserRole::getRoleId, Collectors.toList())));
        Set<Long> roleIds = roleIdsByUser.values().stream()
                .flatMap(List::stream)
                .collect(Collectors.toSet());
        if (roleIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, SysRole> roleById = roleMapper.selectBatchIds(roleIds).stream()
                .collect(Collectors.toMap(SysRole::getId, Function.identity()));
        Map<Long, List<String>> codesByUser = new HashMap<>();
        roleIdsByUser.forEach((userId, ids) -> codesByUser.put(userId, ids.stream()
                .map(roleById::get)
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(SysRole::getSortOrder,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .map(SysRole::getRoleCode)
                .toList()));
        return codesByUser;
    }

    public UserVO detail(Long id) {
        return toVO(requireUser(id));
    }

    @Transactional
    public Long create(UserCreateRequest request) {
        if (!PasswordPolicy.isValid(request.password())) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, PasswordPolicy.message());
        }
        String username = request.username().trim();
        if (userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username)) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "该用户名已被注册");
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

        List<Long> roleIds = request.roleIds();
        if (roleIds == null || roleIds.isEmpty()) {
            SysRole defaultRole = roleMapper.selectOne(
                    new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, DEFAULT_ROLE_CODE));
            roleIds = List.of(defaultRole.getId());
        } else {
            checkRolesExist(roleIds);
        }
        roleIds.forEach(roleId -> userRoleMapper.insertUserRole(user.getId(), roleId));

        log.info("管理员创建用户 id={} username={}", user.getId(), username);
        return user.getId();
    }

    public void update(Long id, UserUpdateRequest request) {
        requireUser(id);
        SysUser update = new SysUser();
        update.setId(id);
        update.setRealName(request.realName());
        update.setEmail(request.email());
        update.setPhone(request.phone());
        userMapper.updateById(update);
    }

    @Transactional
    public void delete(Long id) {
        if (Objects.equals(id, SecurityUtils.currentUserId())) {
            throw new BusinessException(ErrorCode.BUSINESS_ERROR, "不能删除当前登录的账号");
        }
        SysUser user = requireUser(id);
        ensureNotLastSuperAdmin(user, "删除");
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
        userMapper.deleteById(id);
        log.info("管理员删除用户 id={}", id);
    }

    /** 禁用时顺便把 token 版本 +1，让该用户已登录的会话立即失效 */
    @Transactional
    public void updateStatus(Long id, Integer status) {
        SysUser user = requireUser(id);
        if (Objects.equals(id, SecurityUtils.currentUserId()) && status == 0) {
            throw new BusinessException(ErrorCode.BUSINESS_ERROR, "不能禁用当前登录的账号");
        }
        if (status == 0) {
            ensureNotLastSuperAdmin(user, "禁用");
        }
        SysUser update = new SysUser();
        update.setId(id);
        update.setStatus(status);
        userMapper.updateById(update);
        if (status == 0) {
            userMapper.bumpTokenVersion(id);
        }
        log.info("用户 {} 状态改为 {}", user.getUsername(), status);
    }

    /** 覆盖式分配角色：先清空再插入，最后让该用户的旧 token 失效 */
    @Transactional
    public void assignRoles(Long id, List<Long> roleIds) {
        requireUser(id);
        if (roleIds == null || roleIds.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "至少要分配一个角色");
        }
        checkRolesExist(roleIds);
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
        roleIds.forEach(roleId -> userRoleMapper.insertUserRole(id, roleId));
        userMapper.bumpTokenVersion(id);
        log.info("用户 {} 角色更新为 {}", id, roleIds);
    }

    /** 派单时选维修员，有 repair:assign 权限就能调 */
    public List<RepairerVO> listRepairers() {
        return userMapper.selectByRoleCode("REPAIRER").stream()
                .map(u -> new RepairerVO(u.getId(), u.getUsername(),
                        u.getRealName() == null ? u.getUsername() : u.getRealName()))
                .toList();
    }

    private void checkRolesExist(List<Long> roleIds) {
        // 入参可能带重复 id，按去重后的数量比对，否则 [1, 1] 会被误判成"存在不存在的角色 id"
        long distinct = new HashSet<>(roleIds).size();
        long count = roleMapper.selectCount(new LambdaQueryWrapper<SysRole>().in(SysRole::getId, roleIds));
        if (count != distinct) {
            throw new BusinessException(ErrorCode.PARAM_ERROR, "存在不存在的角色 id");
        }
    }

    /**
     * 超级管理员是最后的救命稻草：把最后一个可用超管删掉或禁用，系统就再也没人能进角色权限页，
     * 只能改数据库救回来。维护类系统里这类自锁是典型的"上线后才发现的坑"。
     * selectByRoleCode 只返回 status = 1 的用户，所以这里数出来的就是"还能登录的超管"。
     */
    private void ensureNotLastSuperAdmin(SysUser user, String action) {
        if (!roleMapper.selectRoleCodesByUserId(user.getId()).contains(SUPER_ADMIN_ROLE)) {
            return;
        }
        if (userMapper.selectByRoleCode(SUPER_ADMIN_ROLE).size() <= 1) {
            throw new BusinessException(ErrorCode.BUSINESS_ERROR,
                    "系统至少要保留一个可用的超级管理员，不能" + action + "最后一个");
        }
    }

    private SysUser requireUser(Long id) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        return user;
    }

    private UserVO toVO(SysUser user) {
        return toVO(user, roleMapper.selectRoleCodesByUserId(user.getId()));
    }

    private UserVO toVO(SysUser user, List<String> roles) {
        return new UserVO(user.getId(), user.getUsername(), user.getRealName(), user.getEmail(),
                user.getPhone(), user.getStatus(), roles, user.getCreatedAt());
    }
}
