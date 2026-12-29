package com.whoami.launch.service;

import com.whoami.launch.dto.ApiResponse;
import com.whoami.launch.dto.JwtResponse;
import com.whoami.launch.dto.LoginRequest;
import com.whoami.launch.dto.RegisterRequest;
import com.whoami.launch.dto.UserResponse;

public interface AuthService {

    JwtResponse login(LoginRequest request);

    String register(RegisterRequest request);

    String verifyOtp(String email, String otp);

    String forgotPassword(String email);

    String verifyResetOtp(
            String email,
            String otp
    );

    String updatePassword(
            String email,
            String newPassword
    );

    ApiResponse<Void> deleteUser(String email);

    ApiResponse<Void> changeEmail(
            String currentEmail,
            String newEmail
    );

    ApiResponse<UserResponse> updateFullName(
            String email,
            String newFullName
    );

    JwtResponse refreshToken(String refreshToken);

    JwtResponse googleLogin(com.whoami.launch.dto.GoogleLoginRequest request);
}
