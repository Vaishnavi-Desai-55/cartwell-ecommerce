package com.example.ecommerce_backend.service;

import com.example.ecommerce_backend.dto.LoginRequest;
import com.example.ecommerce_backend.dto.LoginResponse;
import com.example.ecommerce_backend.dto.RegisterRequest;

public interface UserService {

    LoginResponse register(RegisterRequest request);

    LoginResponse login(LoginRequest request);
}