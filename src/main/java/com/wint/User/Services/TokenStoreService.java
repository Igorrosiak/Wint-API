package com.wint.User.Services;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class TokenStoreService {
    private final Map<String, String> tokenCache = new ConcurrentHashMap<>();

    public void storeAccessToken(String refreshToken, String accessToken) {
        tokenCache.put(refreshToken, accessToken);
    }

    public String getAccessToken(String refreshToken) {
        return tokenCache.get(refreshToken);
    }

    public void removeAccessToken(String refreshToken) {
        tokenCache.remove(refreshToken);
    }
}
