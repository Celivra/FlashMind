package com.example.flashmind.module.user;

import com.example.flashmind.module.user.dto.AuthDtos.*;

public interface UserService {
    /** 返回当前登录用户的 ID，未登录时返回非正数或抛出认证异常。 */
    long getUserId();

    LoginResponse register(RegisterRequest req);

    LoginResponse login(LoginRequest req);

    UserVO profile(Long userId);

    UserVO updateProfile(Long userId, UpdateProfileRequest req);

    void changePassword(Long userId, ChangePasswordRequest req);
}
