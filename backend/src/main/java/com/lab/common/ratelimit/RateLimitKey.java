package com.lab.common.ratelimit;

/**
 * 限流维度：按什么维度切分令牌桶。
 */
public enum RateLimitKey {
    /** 当前登录用户（借用提交这类已登录接口） */
    USER,
    /** 客户端 IP（通用接口） */
    IP,
    /** 客户端 IP + 登录用户名（登录接口：既防单账号撞库，又不影响同 IP 其他账号正常登录） */
    LOGIN,
    /** 全站共享一个桶（敏感兜底接口） */
    GLOBAL
}
