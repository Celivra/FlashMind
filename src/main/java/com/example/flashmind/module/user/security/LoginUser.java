package com.example.flashmind.module.user.security;

/** 从已验证的 JWT 提取的请求身份，业务数据归属以 id 为准。 */
public record LoginUser(Long id, String username) {}
