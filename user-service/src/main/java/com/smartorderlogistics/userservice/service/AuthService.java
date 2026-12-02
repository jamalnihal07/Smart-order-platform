package com.smartorderlogistics.userservice.service;

import com.smartorderlogistics.userservice.dto.request.LoginRequest;
import com.smartorderlogistics.userservice.dto.response.LoginResponse;

public interface AuthService {

    LoginResponse login(LoginRequest request);
}