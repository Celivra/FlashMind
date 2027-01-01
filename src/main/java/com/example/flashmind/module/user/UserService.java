package com.example.flashmind.module.user;

public interface UserService {
    /** 返回当前登录用户的 ID，未登录时返回非正数或抛出认证异常。 */
    long getUserId();
}
