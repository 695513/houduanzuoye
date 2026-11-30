package com.lab.common;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 全局异常处理的兜底策略：业务错误照原样透出，而"地址敲错""方法用错"这类
 * 客户端问题不能被当成服务端故障回 500。
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @DisplayName("业务异常：HTTP 状态与业务 code 都来自 ErrorCode")
    void handleBusiness() {
        ResponseEntity<Result<Void>> response =
                handler.handleBusiness(new BusinessException(ErrorCode.CONFLICT, "用户名已存在"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().code()).isEqualTo(ErrorCode.CONFLICT.getCode());
        assertThat(response.getBody().message()).isEqualTo("用户名已存在");
    }

    @Test
    @DisplayName("访问不存在的接口回 404，而不是兜底的 500")
    void handleNoResourceFound() {
        ResponseEntity<Result<Void>> response = handler.handleNoHandler(
                new NoResourceFoundException(HttpMethod.GET, "/api/not-exists"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().code()).isEqualTo(ErrorCode.NOT_FOUND.getCode());
    }

    @Test
    @DisplayName("旧版 NoHandlerFoundException 同样回 404")
    void handleNoHandlerFound() {
        ResponseEntity<Result<Void>> response = handler.handleNoHandler(
                new NoHandlerFoundException("GET", "/api/not-exists", null));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().code()).isEqualTo(ErrorCode.NOT_FOUND.getCode());
    }

    @Test
    @DisplayName("请求方法不支持回 405，并说明支持哪些方法")
    void handleMethodNotAllowed() {
        ResponseEntity<Result<Void>> response = handler.handleMethodNotAllowed(
                new HttpRequestMethodNotSupportedException("PUT", Set.of("GET", "POST")));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(response.getBody().code()).isEqualTo(ErrorCode.METHOD_NOT_ALLOWED.getCode());
        assertThat(response.getBody().message()).contains("PUT").contains("GET");
    }

    @Test
    @DisplayName("请求体不是合法 JSON 回 400，而不是兜底的 500")
    void handleUnreadable() {
        ResponseEntity<Result<Void>> response = handler.handleUnreadable(
                new HttpMessageNotReadableException("JSON parse error",
                        new MockHttpInputMessage(new byte[0])));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().code()).isEqualTo(ErrorCode.PARAM_ERROR.getCode());
        assertThat(response.getBody().message()).contains("请求体");
    }

    @Test
    @DisplayName("未知异常只回通用文案，不把堆栈细节带给前端")
    void handleUnexpected() {
        ResponseEntity<Result<Void>> response = handler.handleUnexpected(new IllegalStateException("内部细节"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().code()).isEqualTo(ErrorCode.SERVER_ERROR.getCode());
        assertThat(response.getBody().message()).doesNotContain("内部细节");
    }
}
