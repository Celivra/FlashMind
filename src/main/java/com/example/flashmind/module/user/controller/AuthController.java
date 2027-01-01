package com.example.flashmind.module.user.controller;

import com.example.flashmind.common.Result;
import com.example.flashmind.module.user.dto.AuthDtos.*;
import com.example.flashmind.module.user.security.LoginUserHolder;
import com.example.flashmind.module.user.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/** 注册和登录返回令牌及用户资料，个人资料与密码操作仅面向当前登录用户。 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserService userService;

    public AuthController(UserService userService) { this.userService = userService; }

    @PostMapping("/register")
    public Result<LoginResponse> register(@Valid @RequestBody RegisterRequest req) {
        return Result.ok(userService.register(req));
    }

    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest req) {
        return Result.ok(userService.login(req));
    }

    @GetMapping("/me")
    public Result<UserVO> me() {
        return Result.ok(userService.profile(LoginUserHolder.get().id()));
    }

    @PutMapping("/me")
    public Result<UserVO> updateMe(@Valid @RequestBody UpdateProfileRequest req) {
        return Result.ok(userService.updateProfile(LoginUserHolder.get().id(), req));
    }

    @PutMapping("/me/password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest req) {
        userService.changePassword(LoginUserHolder.get().id(), req);
        return Result.ok();
    }
}
