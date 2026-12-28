package com.desslms.controller;

import com.desslms.common.ApiResponse;
import com.desslms.dto.ChangePasswordRequest;
import com.desslms.dto.LoginRequest;
import com.desslms.dto.UpdateProfileRequest;
import com.desslms.security.LoginUser;
import com.desslms.service.AuthService;
import com.desslms.vo.AuthVO;
import com.desslms.vo.UserVO;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ApiResponse<AuthVO> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success(authService.login(request));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        if (authorization != null && authorization.startsWith("Bearer ")) {
            authService.logout(authorization.substring(7));
        }
        return ApiResponse.success();
    }

    @GetMapping("/me")
    public ApiResponse<UserVO> me(@AuthenticationPrincipal LoginUser loginUser) {
        return ApiResponse.success(authService.me(loginUser.userId()));
    }

    @PutMapping("/profile")
    public ApiResponse<UserVO> updateProfile(@AuthenticationPrincipal LoginUser loginUser,
                                             @Valid @RequestBody UpdateProfileRequest request) {
        return ApiResponse.success(authService.updateProfile(loginUser.userId(), request));
    }

    @PutMapping("/password")
    public ApiResponse<Void> changePassword(@AuthenticationPrincipal LoginUser loginUser,
                                            @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(loginUser.userId(), request);
        return ApiResponse.success();
    }
}
