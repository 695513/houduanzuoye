package com.lab.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * JWT 签发与解析的边界测试。
 * 这段逻辑一旦出问题，等于任何人都能伪造登录态，但没有被任何用例覆盖过。
 */
class JwtTokenProviderTest {

    private static final String SECRET = "test-secret-key-for-jwt-hs256-signing-0123456789";
    private static final String OTHER_SECRET = "another-secret-key-for-jwt-hs256-signing-9876543210";

    private final JwtTokenProvider provider = new JwtTokenProvider(SECRET, 120);

    @Test
    @DisplayName("签发后能解析出用户 id 与 token 版本")
    void generate_and_parse() {
        String token = provider.generate(7L, 3);

        Claims claims = provider.parse(token);

        assertEquals("7", claims.getSubject());
        assertEquals(3, claims.get(JwtTokenProvider.CLAIM_TOKEN_VERSION, Integer.class));
    }

    @Test
    @DisplayName("过期时间按配置换算成秒")
    void expireSeconds() {
        assertEquals(7200L, provider.getExpireSeconds());
    }

    @Test
    @DisplayName("签名被改动后解析失败")
    void parse_tamperedSignature() {
        String token = provider.generate(7L, 0);
        char last = token.charAt(token.length() - 1);
        String tampered = token.substring(0, token.length() - 1) + (last == 'A' ? 'B' : 'A');

        assertThrows(JwtException.class, () -> provider.parse(tampered));
    }

    @Test
    @DisplayName("换一个密钥签发的 token 解析失败")
    void parse_wrongSecret() {
        String foreign = new JwtTokenProvider(OTHER_SECRET, 120).generate(7L, 0);

        assertThrows(JwtException.class, () -> provider.parse(foreign));
    }

    @Test
    @DisplayName("已过期的 token 解析失败")
    void parse_expired() {
        // 负数有效期的实例产出的就是已过期的 token
        String expired = new JwtTokenProvider(SECRET, -1).generate(7L, 0);

        assertThrows(JwtException.class, () -> provider.parse(expired));
    }
}
