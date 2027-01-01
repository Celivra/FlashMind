package com.example.flashmind.module.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.example.flashmind.module.user.UserService;
import com.example.flashmind.common.BizException;
import com.example.flashmind.module.user.dto.AuthDtos.*;
import com.example.flashmind.module.user.entity.User;
import com.example.flashmind.module.user.mapper.UserMapper;
import com.example.flashmind.module.user.security.JwtUtil;
import com.example.flashmind.module.user.security.LoginUserHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/** 处理注册、登录及资料维护，密码校验和编码统一交给 PasswordEncoder。 */
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {
    @Override
    public long getUserId() {
        return LoginUserHolder.get().id();
    }

    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public UserServiceImpl(PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    @Override
    public LoginResponse register(RegisterRequest req) {
        Long count = count(new LambdaQueryWrapper<User>().eq(User::getUsername, req.username()));
        if (count > 0) throw new BizException("用户名已存在");
        String email = normalizeEmail(req.email());
        if (email != null) {
            Long emailCount = count(new LambdaQueryWrapper<User>().eq(User::getEmail, email));
            if (emailCount > 0) throw new BizException("邮箱已被使用");
        }
        User user = new User();
        user.setUsername(req.username());
        user.setPassword(passwordEncoder.encode(req.password()));
        user.setNickname(req.nickname() == null || req.nickname().isBlank() ? req.username() : req.nickname());
        user.setEmail(email);
        user.setStatus(1);
        save(user);
        String token = jwtUtil.generate(user.getId(), user.getUsername());
        return new LoginResponse(token, UserVO.of(user));
    }

    @Override
    public LoginResponse login(LoginRequest req) {
        User user = getOne(new LambdaQueryWrapper<User>().eq(User::getUsername, req.username()));
        // 账号不存在与密码错误共用提示，避免透露用户名是否已注册。
        if (user == null || !passwordEncoder.matches(req.password(), user.getPassword()))
            throw new BizException(401, "用户名或密码错误");
        if (user.getStatus() == null || user.getStatus() != 1) throw new BizException(403, "账号已被禁用");
        String token = jwtUtil.generate(user.getId(), user.getUsername());
        return new LoginResponse(token, UserVO.of(user));
    }

    @Override
    public UserVO profile(Long userId) {
        User user = getById(userId);
        if (user == null) throw new BizException(404, "用户不存在");
        return UserVO.of(user);
    }

    @Override
    public UserVO updateProfile(Long userId, UpdateProfileRequest req) {
        User user = getById(userId);
        if (user == null) throw new BizException(404, "用户不存在");
        if (req.nickname() != null) user.setNickname(req.nickname());
        if (req.email() != null) {
            String email = normalizeEmail(req.email());
            if (email != null) {
                // 修改邮箱时排除本人，保留原邮箱也允许提交。
                Long c = count(new LambdaQueryWrapper<User>().eq(User::getEmail, email).ne(User::getId, userId));
                if (c > 0) throw new BizException("邮箱已被使用");
            }
            user.setEmail(email);
        }
        if (req.avatar() != null) user.setAvatar(req.avatar());
        updateById(user);
        return UserVO.of(user);
    }

    @Override
    public void changePassword(Long userId, ChangePasswordRequest req) {
        User user = getById(userId);
        if (user == null) throw new BizException(404, "用户不存在");
        if (!passwordEncoder.matches(req.oldPassword(), user.getPassword()))
            throw new BizException(400, "原密码错误");
        user.setPassword(passwordEncoder.encode(req.newPassword()));
        updateById(user);
    }

    /** 空串统一转 null：email 列有唯一索引，多个空串会互相冲突。 */
    private static String normalizeEmail(String email) {
        return email == null || email.isBlank() ? null : email.strip();
    }
}