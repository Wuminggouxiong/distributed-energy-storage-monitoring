package com.desslms.security;

import java.util.List;

public record LoginUser(Long userId, String username, List<String> roles) {

    public boolean hasRole(String roleCode) {
        return roles != null && roles.contains(roleCode);
    }
}
