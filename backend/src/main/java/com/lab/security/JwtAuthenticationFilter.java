package com.lab.security;

import com.lab.module.system.entity.SysUser;
import com.lab.module.system.mapper.SysPermissionMapper;
import com.lab.module.system.mapper.SysRoleMapper;
import com.lab.module.system.mapper.SysUserMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * JWT 认证过滤器，每个请求执行一次：
 * 1. 取 Authorization: Bearer xxx
 * 2. 验签 + 验过期
 * 3. 比对 token_version（退出登录/被禁用/改权限后，旧 token 在这里被判失效）
 * 4. 从数据库装载角色与权限，放进 SecurityContext
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String HEADER = "Authorization";
    private static final String PREFIX = "Bearer ";

    private final JwtTokenProvider jwtTokenProvider;
    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysPermissionMapper permissionMapper;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader(HEADER);
        if (header == null || !header.startsWith(PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring(PREFIX.length()).trim();
        try {
            Claims claims = jwtTokenProvider.parse(token);
            Long userId = Long.valueOf(claims.getSubject());
            Integer tokenVersion = claims.get(JwtTokenProvider.CLAIM_TOKEN_VERSION, Integer.class);

            SysUser user = userMapper.selectById(userId);
            // 用户不存在、被禁用、或 token 版本对不上 -> 不设置认证，后续由 entryPoint 返回 401
            if (user == null
                    || !Objects.equals(user.getStatus(), 1)
                    || !Objects.equals(user.getTokenVersion(), tokenVersion)) {
                log.debug("token 已失效 userId={}", userId);
                filterChain.doFilter(request, response);
                return;
            }

            List<String> roles = roleMapper.selectRoleCodesByUserId(userId);
            Set<String> permissions = new LinkedHashSet<>(permissionMapper.selectPermCodesByUserId(userId));

            List<SimpleGrantedAuthority> authorities = new ArrayList<>();
            roles.forEach(r -> authorities.add(new SimpleGrantedAuthority("ROLE_" + r)));
            permissions.forEach(p -> authorities.add(new SimpleGrantedAuthority(p)));

            LoginUser loginUser = new LoginUser(user.getId(), user.getUsername(), user.getRealName(),
                    user.getTokenVersion(), roles, permissions);

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(loginUser, null, authorities);
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("JWT 解析失败: {}", e.getMessage());
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }
}
