package com.example.flashmind.module.user;

import com.example.flashmind.module.user.dto.AuthDtos.*;

/** 提供账号管理和当前用户身份查询，生成模块通过此接口取得记录所有者。 */
public interface UserService {
    /** 返回当前登录用户的 ID，未登录时返回非正数或抛出认证异常。 */
    long getUserId();

    LoginResponse register(RegisterRequest req);

    LoginResponse login(LoginRequest req);

    UserVO profile(Long userId);

    UserVO updateProfile(Long userId, UpdateProfileRequest req);

    void changePassword(Long userId, ChangePasswordRequest req);
}
