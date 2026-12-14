package com.hireflow.controller;
import com.hireflow.dto.*;
import com.hireflow.entity.User;
import com.hireflow.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    // Register Endpoint
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<String>> register(@Valid @RequestBody RegisterRequestDTO requestDTO) {
        userService.registerUser(requestDTO.getEmail(), requestDTO.getPassword());
        ApiResponse<String> response = new ApiResponse<>(
                true, "User registered successfully!", null
        );
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    // Login Endpoint

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponseDTO>> login(
            @Valid @RequestBody LoginRequestDTO requestDTO) {

        AuthResponseDTO token = userService.loginUser(
                requestDTO.getEmail(),
                requestDTO.getPassword()
        );

        ApiResponse<AuthResponseDTO> response = new ApiResponse<>(
                true,
                "Login successful!",
                token
        );

        return ResponseEntity.ok(response);
    }
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponseDTO>> refresh(
            @RequestBody RefreshTokenRequestDTO request) {

        AuthResponseDTO tokens =
                userService.refreshTokens(request.getRefreshToken());

        ApiResponse<AuthResponseDTO> response = new ApiResponse<>(
                true,
                "Tokens refreshed successfully!",
                tokens
        );

        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @RequestBody RefreshTokenRequestDTO request) {

        userService.logout(request.getRefreshToken());

        ApiResponse<Void> response = new ApiResponse<>(
                true,
                "Logged out successfully!",
                null
        );

        return ResponseEntity.ok(response);
    }
    @PostMapping("/logout-all")
    public ResponseEntity<ApiResponse<Void>> logoutAll() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        userService.logoutAll(email);

        ApiResponse<Void> response = new ApiResponse<>(
                true,
                "Logged out from all devices successfully!",
                null
        );

        return ResponseEntity.ok(response);
    }


}