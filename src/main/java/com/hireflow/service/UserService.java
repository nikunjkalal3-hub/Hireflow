
package com.hireflow.service;

import com.hireflow.dto.AuthResponseDTO;
import com.hireflow.entity.RefreshToken;
import com.hireflow.entity.User;
import com.hireflow.exception.DuplicateEmailException;
import com.hireflow.repository.RefreshTokenRepository;
import com.hireflow.repository.UserRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            JwtService jwtService) {

        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtService = jwtService;
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    public User registerUser(String email, String rawPassword) {

        if (userRepository.existsByEmail(email)) {
            throw new DuplicateEmailException("Email is already registered: " + email);
        }

        String encodedPassword = passwordEncoder.encode(rawPassword);
        User newUser = new User(email, encodedPassword);

        return userRepository.save(newUser);
    }

    @Transactional
    public AuthResponseDTO loginUser(String email, String rawPassword) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("Invalid email or password"));

        if (!passwordEncoder.matches(rawPassword, user.getPassword())) {
            throw new RuntimeException("Invalid email or password");
        }

        String accessToken = jwtService.generateAccessToken(user.getEmail());
        String refreshToken = jwtService.generateRefreshToken(user.getEmail());

        RefreshToken storedToken = new RefreshToken();
        storedToken.setTokenHash(jwtService.hashToken(refreshToken));
        storedToken.setUser(user);
        storedToken.setExpiresAt(Instant.now().plusSeconds(7 * 24 * 60 * 60));

        refreshTokenRepository.save(storedToken);

        return new AuthResponseDTO(accessToken, refreshToken);
    }
    @Transactional
    public AuthResponseDTO refreshTokens(String refreshToken) {

        String tokenHash = jwtService.hashToken(refreshToken);

        RefreshToken storedToken = refreshTokenRepository
                .findByTokenHash(tokenHash)
                .orElseThrow(() ->
                        new BadCredentialsException("Invalid refresh token"));

        if (storedToken.isRevoked()
                || storedToken.getExpiresAt().isBefore(Instant.now())) {
            throw new BadCredentialsException("Invalid refresh token");
        }

        String email = storedToken.getUser().getEmail();

        if (!jwtService.isRefreshTokenValid(refreshToken, email)) {
            throw new BadCredentialsException("Invalid refresh token");
        }

        // Revoke the old refresh token
        storedToken.setRevoked(true);
        refreshTokenRepository.save(storedToken);

        // Generate replacement tokens
        String newAccessToken = jwtService.generateAccessToken(email);
        String newRefreshToken = jwtService.generateRefreshToken(email);

        // Store only the hash of the new refresh token
        RefreshToken replacementToken = new RefreshToken();
        replacementToken.setTokenHash(
                jwtService.hashToken(newRefreshToken));
        replacementToken.setUser(storedToken.getUser());
        replacementToken.setExpiresAt(
                Instant.now().plusSeconds(7 * 24 * 60 * 60));

        refreshTokenRepository.save(replacementToken);

        return new AuthResponseDTO(newAccessToken, newRefreshToken);
    }
    @Transactional
    public void logout(String refreshToken) {

        String tokenHash = jwtService.hashToken(refreshToken);

        refreshTokenRepository.findByTokenHash(tokenHash)
                .ifPresent(token -> {
                    token.setRevoked(true);
                    refreshTokenRepository.save(token);
                });
    }
    @Transactional
    public void logoutAll(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        refreshTokenRepository.revokeAllActiveTokensByUserId(user.getId());
    }
}
