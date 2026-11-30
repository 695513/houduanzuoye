package com.lab.common;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 密码规则测试：注册与后台建用户共用这一处规则，改坏了要能立刻被发现。
 */
class PasswordPolicyTest {

    @Test
    @DisplayName("字母+数字且长度达标时通过")
    void valid() {
        assertTrue(PasswordPolicy.isValid("abc123"));
        assertTrue(PasswordPolicy.isValid("Stu@123"));
        assertTrue(PasswordPolicy.isValid("A1".repeat(16)));
    }

    @Test
    @DisplayName("空值与纯数字/纯字母都拒绝")
    void invalid() {
        assertFalse(PasswordPolicy.isValid(null));
        assertFalse(PasswordPolicy.isValid(""));
        assertFalse(PasswordPolicy.isValid("123456"));
        assertFalse(PasswordPolicy.isValid("abcdef"));
    }

    @Test
    @DisplayName("长度不在 6~32 之间时拒绝")
    void invalidLength() {
        assertFalse(PasswordPolicy.isValid("a1b2c"));
        assertFalse(PasswordPolicy.isValid("a1" + "b".repeat(31)));
    }

    @Test
    @DisplayName("提示文案与规则保持一致")
    void message() {
        assertEquals("密码至少 6 位，且必须同时包含字母和数字", PasswordPolicy.message());
    }
}
