package com.desslms.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record UserCreateRequest(
        @NotBlank(message = "用户名不能为空") @Size(min = 3, max = 32, message = "用户名长度应为3-32位") String username,
        @NotBlank(message = "密码不能为空") @Size(min = 6, max = 64, message = "密码长度应为6-64位") String password,
        @NotBlank(message = "姓名不能为空") @Size(max = 64, message = "姓名不能超过64个字符") String realName,
        @Size(max = 32, message = "手机号不能超过32个字符") String phone,
        @Email(message = "邮箱格式不正确") @Size(max = 128, message = "邮箱不能超过128个字符") String email,
        @NotEmpty(message = "至少选择一个角色") List<String> roleCodes
) {
}
