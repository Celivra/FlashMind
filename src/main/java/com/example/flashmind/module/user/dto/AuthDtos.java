package com.example.flashmind.module.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 认证请求与响应的数据结构。返回用户资料时通过 UserVO 排除密码哈希。 */
public class AuthDtos {
    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 50) String username,
            @NotBlank @Size(min = 6, max = 64) String password,
            @Size(max = 50) String nickname,
            @Email @Size(max = 100) String email) {}

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {}

    public record LoginResponse(String token, UserVO user) {}

    public record UserVO(Long id, String username, String nickname, String email, String avatar) {
        public static UserVO of(com.example.flashmind.module.user.entity.User u) {
            return new UserVO(u.getId(), u.getUsername(), u.getNickname(), u.getEmail(), u.getAvatar());
        }
    }

    public record UpdateProfileRequest(@Size(max = 50) String nickname,
                                       @Email @Size(max = 100) String email,
                                       @Size(max = 255) String avatar) {}

    public record ChangePasswordRequest(@NotBlank String oldPassword, @NotBlank @Size(min = 6, max = 64) String newPassword) {}
}
