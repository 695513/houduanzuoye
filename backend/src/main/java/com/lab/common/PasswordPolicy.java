package com.lab.common;

import java.util.regex.Pattern;

/**
 * 密码规则：至少 6 位，且必须同时包含字母和数字。
 * 注册和后台建用户都要用，集中一处，避免两处规则不一致。
 */
public final class PasswordPolicy {

    private static final Pattern RULE = Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d).{6,32}$");
    private static final String MESSAGE = "密码至少 6 位，且必须同时包含字母和数字";

    private PasswordPolicy() {
    }

    public static boolean isValid(String rawPassword) {
        return rawPassword != null && RULE.matcher(rawPassword).matches();
    }

    public static String message() {
        return MESSAGE;
    }
}
