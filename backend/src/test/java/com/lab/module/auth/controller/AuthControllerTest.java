package com.lab.module.auth.controller;

import com.lab.common.GlobalExceptionHandler;
import com.lab.module.auth.dto.LoginRequest;
import com.lab.module.auth.dto.LoginResponse;
import com.lab.module.auth.dto.UserInfoVO;
import com.lab.module.auth.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 接口层测试：只测 Controller 的接参与返回格式，Service 用 mock。
 */
@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController authController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(authController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("登录接口：成功返回 code=0 与 token")
    void login_returnsToken() throws Exception {
        UserInfoVO user = new UserInfoVO(4L, "student", "陆同学", "stu@lab.edu.cn",
                List.of("STUDENT"), Set.of("device:list"));
        when(authService.login(any(LoginRequest.class)))
                .thenReturn(new LoginResponse("fake.jwt.token", "Bearer", 7200L, user));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"student\",\"password\":\"Stu@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.token").value("fake.jwt.token"))
                .andExpect(jsonPath("$.data.user.username").value("student"));
    }

    @Test
    @DisplayName("登录接口：缺少密码返回 400 与字段级提示")
    void login_missingPassword() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"student\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(1001))
                .andExpect(jsonPath("$.message").value("密码不能为空"));
    }

    @Test
    @DisplayName("当前用户接口：返回角色与权限列表")
    void me_returnsPermissions() throws Exception {
        UserInfoVO user = new UserInfoVO(4L, "student", "陆同学", "stu@lab.edu.cn",
                List.of("STUDENT"), Set.of("device:list", "borrow:create"));
        when(authService.me()).thenReturn(user);

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roles[0]").value("STUDENT"))
                .andExpect(jsonPath("$.data.permissions").isArray());
    }
}
