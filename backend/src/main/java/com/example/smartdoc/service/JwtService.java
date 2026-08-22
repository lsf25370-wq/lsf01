package com.example.smartdoc.service;

import com.example.smartdoc.config.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class JwtService {
    
    private final JwtUtil jwtUtil;
    
    public String generateToken(Long userId, String username) {
        return jwtUtil.generateToken(userId, username);
    }
    
    public String extractUserId(String token) {
        return jwtUtil.extractUserId(token);
    }
    
    public String extractUsername(String token) {
        return jwtUtil.extractUsername(token);
    }
    
    public boolean validateToken(String token) {
        return jwtUtil.validateToken(token);
    }
}
