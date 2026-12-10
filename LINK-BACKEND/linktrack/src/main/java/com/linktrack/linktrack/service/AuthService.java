package com.linktrack.linktrack.service;

import com.linktrack.linktrack.config.AppProperties;
import com.linktrack.linktrack.dto.auth.AuthResponse;
import com.linktrack.linktrack.dto.auth.ChangePasswordRequest;
import com.linktrack.linktrack.dto.auth.LoginRequest;
import com.linktrack.linktrack.dto.auth.RegisterRequest;
import com.linktrack.linktrack.dto.auth.UserProfileResponse;
import com.linktrack.linktrack.entity.Role;
import com.linktrack.linktrack.entity.User;
import com.linktrack.linktrack.exception.BadRequestException;
import com.linktrack.linktrack.exception.ResourceNotFoundException;
import com.linktrack.linktrack.repository.UserRepository;
import com.linktrack.linktrack.security.JwtService;
import com.linktrack.linktrack.security.RateLimiterService;
import com.linktrack.linktrack.security.SessionActivityService;
import com.linktrack.linktrack.security.TokenRevocationService;
import com.linktrack.linktrack.security.UserPrincipal;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Handles user registration, authentication, profile retrieval, logout, and password updates.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final TokenRevocationService tokenRevocationService;
    private final SessionActivityService sessionActivityService;
    private final RateLimiterService rateLimiterService;
    private final AppProperties appProperties;

    @Transactional
    public AuthResponse register(RegisterRequest request, String clientIp) {
        rateLimiterService.checkRateLimit(
                "auth:register",
                clientIp,
                appProperties.getRateLimit().getAuthMaxRequests(),
                appProperties.getRateLimit().getAuthWindowSeconds()
        );

        String normalizedEmail = normalizeEmail(request.getEmail());
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            // Equalize BCrypt work time and avoid explicit account-existence confirmation.
            passwordEncoder.encode(request.getPassword());
            throw new BadRequestException("Unable to complete registration. Please check your details or sign in.");
        }

        User user = User.builder()
                .name(request.getName().trim())
                .email(normalizedEmail)
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.USER)
                .build();

        User saved = userRepository.save(user);
        log.info("Registered new user id={}", saved.getId());

        UserPrincipal principal = new UserPrincipal(saved);
        return buildAuthResponse(principal);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request, String clientIp) {
        rateLimiterService.checkRateLimit(
                "auth:login",
                clientIp,
                appProperties.getRateLimit().getAuthMaxRequests(),
                appProperties.getRateLimit().getAuthWindowSeconds()
        );

        String normalizedEmail = normalizeEmail(request.getEmail());
        rateLimiterService.checkRateLimit(
                "auth:login:email",
                normalizedEmail,
                appProperties.getRateLimit().getLoginEmailMaxRequests(),
                appProperties.getRateLimit().getLoginEmailWindowSeconds()
        );

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.getPassword())
        );

        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        return buildAuthResponse(principal);
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getCurrentUser(UserPrincipal principal) {
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));
        return toProfileResponse(user);
    }

    public void logout(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return;
        }
        String token = authorizationHeader.substring(7).trim();
        if (token.isEmpty()) {
            return;
        }
        try {
            Claims claims = jwtService.parseClaims(token);
            String tokenId = jwtService.extractTokenId(claims);
            tokenRevocationService.revokeToken(
                    tokenId,
                    jwtService.extractExpiration(claims)
            );
            sessionActivityService.invalidateSession(tokenId);
        } catch (JwtException | IllegalArgumentException ignored) {
            // Already expired or invalid tokens require no revocation entry.
        }
    }

    @Transactional
    public AuthResponse changePassword(UserPrincipal principal, ChangePasswordRequest request) {
        rateLimiterService.checkRateLimit(
                "auth:change-password",
                "user:" + principal.getId(),
                appProperties.getRateLimit().getChangePasswordMaxRequests(),
                appProperties.getRateLimit().getChangePasswordWindowSeconds()
        );

        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BadRequestException("Current password is incorrect");
        }
        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new BadRequestException("New password must differ from current password");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setTokenVersion(user.getTokenVersion() + 1);
        User updated = userRepository.saveAndFlush(user);
        log.info("Password updated and prior sessions revoked for user id={}", updated.getId());
        return buildAuthResponse(new UserPrincipal(updated));
    }

    private AuthResponse buildAuthResponse(UserPrincipal principal) {
        String token = jwtService.generateToken(principal);
        Claims claims = jwtService.parseClaims(token);
        sessionActivityService.recordSession(
                jwtService.extractTokenId(claims),
                jwtService.getIdleTimeoutMs()
        );
        UserProfileResponse profile = UserProfileResponse.builder()
                .id(principal.getId())
                .name(principal.getName())
                .email(principal.getEmail())
                .role(principal.getRole())
                .createdAt(principal.getCreatedAt())
                .build();

        return AuthResponse.builder()
                .accessToken(token)
                .tokenType("Bearer")
                .expiresInMs(jwtService.getExpirationMs())
                .user(profile)
                .build();
    }

    private UserProfileResponse toProfileResponse(User user) {
        return UserProfileResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole())
                .createdAt(user.getCreatedAt())
                .build();
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
