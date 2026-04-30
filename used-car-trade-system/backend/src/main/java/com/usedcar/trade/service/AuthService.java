package com.usedcar.trade.service;

import com.usedcar.trade.dto.LoginRequest;
import com.usedcar.trade.dto.RegisterRequest;
import java.util.Map;

public interface AuthService {
    Map<String, Object> register(RegisterRequest request);

    Map<String, Object> login(LoginRequest request);
}
