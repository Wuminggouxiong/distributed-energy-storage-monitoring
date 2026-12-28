package com.desslms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.desslms.common.BusinessException;
import com.desslms.dto.ChangePasswordRequest;
import com.desslms.dto.LoginRequest;
import com.desslms.dto.UpdateProfileRequest;
import com.desslms.entity.SysUser;
import com.desslms.mapper.UserMapper;
import com.desslms.mapper.UserRoleMapper;
import com.desslms.security.JwtService;
import com.desslms.security.TokenBlacklistService;
import com.desslms.vo.AuthVO;
import com.desslms.vo.UserVO;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuthService {

    private final UserMapper userMapper;
    private final UserRoleMapper userRoleMapper;
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenBlacklistService tokenBlacklistService;

    public AuthService(UserMapper userMapper, UserRoleMapper userRoleMapper, UserService userService,
                       PasswordEncoder passwordEncoder, JwtService jwtService,
                       TokenBlacklistService tokenBlacklistService) {
        this.userMapper = userMapper;
        this.userRoleMapper = userRoleMapper;
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.tokenBlacklistService = tokenBlacklistService;
    }

    public AuthVO login(LoginRequest request) {
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, request.username().trim())
                .last("LIMIT 1"));
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BusinessException(401, "用户名或密码错误");
        }
        if (!"ENABLED".equals(user.getStatus())) {
            throw new BusinessException(403, "账号已被禁用，请联系管理员");
        }
        List<String> roles = userRoleMapper.selectRoleCodesByUserId(user.getId());
        if (roles.isEmpty()) {
            throw new BusinessException(403, "账号未分配角色");
        }
        String token = jwtService.generateToken(user.getId(), user.getUsername(), roles);
        return new AuthVO(token, userService.toVo(user));
    }

    public void logout(String token) {
        if (token != null && !token.isBlank()) {
            try {
                tokenBlacklistService.revoke(token, jwtService.getExpiration(token));
            } catch (Exception ignored) {
                // An expired or malformed token is already unusable.
            }
        }
    }

    public UserVO me(Long userId) {
        return userService.getVo(userId);
    }

    @Transactional
    public UserVO updateProfile(Long userId, UpdateProfileRequest request) {
        SysUser user = userService.requireUser(userId);
        user.setRealName(request.realName().trim());
        user.setPhone(trimToNull(request.phone()));
        user.setEmail(trimToNull(request.email()));
        userMapper.updateById(user);
        return userService.getVo(userId);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        SysUser user = userService.requireUser(userId);
        if (!passwordEncoder.matches(request.oldPassword(), user.getPasswordHash())) {
            throw BusinessException.badRequest("原密码不正确");
        }
        if (request.oldPassword().equals(request.newPassword())) {
            throw BusinessException.badRequest("新密码不能与原密码相同");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userMapper.updateById(user);
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
