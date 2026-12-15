package com.lab.module.auth.controller;

import com.lab.common.Result;
import com.lab.common.ratelimit.RateLimit;
import com.lab.common.ratelimit.RateLimitKey;
import com.lab.module.auth.dto.LoginRequest;
import com.lab.module.auth.dto.LoginResponse;
import com.lab.module.auth.dto.RegisterRequest;
import com.lab.module.auth.dto.UserInfoVO;
import com.lab.module.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口。Controller 只负责接参和返回，业务规则在 AuthService。
 */
@Tag(name = "认证")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "注册（默认分配学生角色）")
    @PostMapping("/register")
    public Result<Long> register(@Valid @RequestBody RegisterRequest request) {
        return Result.ok(authService.register(request));
    }

    @Operation(summary = "登录，返回 JWT")
    @RateLimit(limit = 10, windowSeconds = 60, key = RateLimitKey.LOGIN)
    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    @Operation(summary = "退出登录（服务端让旧 token 失效）")
    @PostMapping("/logout")
    public Result<Void> logout() {
        authService.logout();
        return Result.ok();
    }

    @Operation(summary = "当前用户信息（含角色与权限码）")
    @GetMapping("/me")
    public Result<UserInfoVO> me() {
        return Result.ok(authService.me());
    }
}
