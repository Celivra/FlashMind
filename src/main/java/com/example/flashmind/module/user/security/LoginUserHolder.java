package com.example.flashmind.module.user.security;

/** 只在当前请求线程保存身份。请求结束时由过滤器清理，防止线程复用时遗留上一次登录信息。 */
public final class LoginUserHolder {
    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();
    private LoginUserHolder() {}
    public static void set(LoginUser user) { HOLDER.set(user); }
    /** 要求调用方处于已认证的请求中，身份缺失时统一返回 401。 */
    public static LoginUser get() {
        LoginUser u = HOLDER.get();
        if (u == null) throw new com.example.flashmind.common.BizException(401, "未登录或登录已过期");
        return u;
    }
    public static void clear() { HOLDER.remove(); }
}
