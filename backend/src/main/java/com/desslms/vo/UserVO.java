package com.desslms.vo;

import java.time.LocalDateTime;
import java.util.List;

public record UserVO(
        Long id,
        String username,
        String realName,
        String phone,
        String email,
        String status,
        List<String> roles,
        List<String> roleNames,
        LocalDateTime createdAt
) {
}
