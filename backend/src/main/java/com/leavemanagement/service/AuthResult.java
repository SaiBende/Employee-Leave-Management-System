package com.leavemanagement.service;

import com.leavemanagement.dto.AuthResponse;

public record AuthResult(String token, AuthResponse user) {
}
