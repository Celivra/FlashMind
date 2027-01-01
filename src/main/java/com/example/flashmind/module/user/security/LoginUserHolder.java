package com.example.flashmind.module.user.security;

public final class LoginUserHolder {
    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();
    private LoginUserHolder() {}
    public static void set(LoginUser user) { HOLDER.set(user); }
    public static LoginUser get() {
        LoginUser u = HOLDER.get();
        if (u == null) throw new com.example.flashmind.common.BizException(401, "未登录或登录已过期");
        return u;
    }
    public static void clear() { HOLDER.remove(); }
}
