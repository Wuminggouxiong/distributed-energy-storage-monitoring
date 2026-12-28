package com.desslms.security;

import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 第一阶段使用进程内黑名单完成退出登录。服务重启后黑名单清空，生产环境可替换为 Redis。
 */
@Component
public class TokenBlacklistService {

    private final Map<String, Long> revokedTokens = new ConcurrentHashMap<>();

    public void revoke(String token, Date expiration) {
        if (token != null && expiration != null) {
            revokedTokens.put(token, expiration.getTime());
        }
    }

    public boolean isRevoked(String token) {
        Long expiration = revokedTokens.get(token);
        if (expiration == null) {
            return false;
        }
        if (expiration <= System.currentTimeMillis()) {
            revokedTokens.remove(token);
            return false;
        }
        return true;
    }
}
