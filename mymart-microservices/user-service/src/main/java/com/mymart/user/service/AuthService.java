package com.mymart.user.service;

import com.mymart.common.exception.BadRequestException;
import com.mymart.common.exception.DuplicateResourceException;
import com.mymart.common.exception.ResourceNotFoundException;
import com.mymart.common.exception.UnauthorizedException;
import com.mymart.common.utils.SecurityUtils;
import com.mymart.common.utils.SlugUtil;
import com.mymart.user.dto.*;
import com.mymart.user.entity.*;
import com.mymart.user.event.UserEventPublisher;
import com.mymart.user.repository.*;
import com.mymart.user.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserEventPublisher eventPublisher;

    private static final long RESET_EMAIL_COOLDOWN_SECONDS = 60;
    private static final long VERIFICATION_TOKEN_TTL_HOURS = 24;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException("Passwords do not match");
        }
        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email is already registered");
        }
        if (userRepository.existsByMobile(request.getMobile())) {
            throw new DuplicateResourceException("Mobile number is already registered");
        }

        User user = User.builder()
                .firstName(request.getFirstName().trim())
                .lastName(request.getLastName().trim())
                .email(email)
                .mobile(request.getMobile())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(Role.CUSTOMER)
                .status(UserStatus.ACTIVE)
                .emailVerified(false)
                .build();
        user = userRepository.save(user);

        eventPublisher.publishNotification(user.getId(), "SYSTEM", "Welcome to MyMart",
                "Your account has been created successfully.", "ORD-" + user.getId());

        // Welcome + email verification events (consumed by notification-service)
        eventPublisher.publishEmailEvent("WELCOME", user.getId(), user.getEmail(),
                user.getFirstName(), user.getLastName(), null);
        sendVerificationEmail(user);

        return buildAuthResponse(user);
    }

    private void sendVerificationEmail(User user) {
        emailVerificationTokenRepository.deleteByUser_Id(user.getId());
        String token = SlugUtil.randomToken();
        emailVerificationTokenRepository.save(EmailVerificationToken.builder()
                .user(user)
                .token(token)
                .expiresAt(LocalDateTime.now().plusHours(VERIFICATION_TOKEN_TTL_HOURS))
                .used(false)
                .build());
        eventPublisher.publishEmailEvent("EMAIL_VERIFICATION", user.getId(), user.getEmail(),
                user.getFirstName(), user.getLastName(), token);
    }

    @Transactional
    public void verifyEmail(String token) {
        EmailVerificationToken verificationToken = emailVerificationTokenRepository.findByToken(token)
                .orElseThrow(() -> new BadRequestException("Invalid or expired verification link"));
        if (verificationToken.isUsed() || verificationToken.isExpired()) {
            throw new BadRequestException("Invalid or expired verification link");
        }
        User user = verificationToken.getUser();
        user.setEmailVerified(true);
        userRepository.save(user);
        verificationToken.setUsed(true);
        emailVerificationTokenRepository.save(verificationToken);
    }

    @Transactional
    public void resendVerificationEmail() {
        User user = getCurrentUserEntity();
        if (user.isEmailVerified()) {
            throw new BadRequestException("Email is already verified");
        }
        emailVerificationTokenRepository.findTopByUser_IdOrderByCreatedAtDesc(user.getId())
                .ifPresent(t -> {
                    if (t.getCreatedAt().plusSeconds(RESET_EMAIL_COOLDOWN_SECONDS).isAfter(LocalDateTime.now())) {
                        throw new BadRequestException("Please wait before requesting another verification email");
                    }
                });
        sendVerificationEmail(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail().trim().toLowerCase())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new UnauthorizedException("Account is not active");
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        return buildAuthResponse(user);
    }

    @Transactional
    public void logout(String refreshToken) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            refreshTokenRepository.findByTokenHash(hashToken(refreshToken))
                    .ifPresent(token -> {
                        token.setRevoked(true);
                        refreshTokenRepository.save(token);
                    });
        }
        refreshTokenRepository.revokeAllByUserId(SecurityUtils.getCurrentUserId());
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        userRepository.findByEmail(request.getEmail().trim().toLowerCase()).ifPresent(user -> {
            // Rate limit: one reset email per user per cooldown window
            passwordResetTokenRepository.findTopByUser_IdOrderByCreatedAtDesc(user.getId())
                    .ifPresent(t -> {
                        if (t.getCreatedAt().plusSeconds(RESET_EMAIL_COOLDOWN_SECONDS).isAfter(LocalDateTime.now())) {
                            throw new BadRequestException("Please wait before requesting another reset link");
                        }
                    });

            passwordResetTokenRepository.deleteByUser_Id(user.getId());
            String token = SlugUtil.randomToken();
            PasswordResetToken resetToken = PasswordResetToken.builder()
                    .user(user)
                    .token(token)
                    .expiresAt(LocalDateTime.now().plusHours(1))
                    .used(false)
                    .build();
            passwordResetTokenRepository.save(resetToken);

            eventPublisher.publishEmailEvent("PASSWORD_RESET", user.getId(), user.getEmail(),
                    user.getFirstName(), user.getLastName(), token);
            log.info("Password reset token generated for user {}", user.getId());
        });
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        PasswordResetToken resetToken = passwordResetTokenRepository.findByToken(request.getToken())
                .orElseThrow(() -> new BadRequestException("Invalid or expired reset token"));

        if (resetToken.isUsed() || resetToken.isExpired()) {
            throw new BadRequestException("Invalid or expired reset token");
        }

        User user = resetToken.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        userRepository.save(user);

        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);
        refreshTokenRepository.revokeAllByUserId(user.getId());
    }

    @Transactional
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        RefreshToken stored = refreshTokenRepository.findByTokenHash(hashToken(request.getRefreshToken()))
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        if (stored.isRevoked() || stored.isExpired()) {
            throw new UnauthorizedException("Refresh token is expired or revoked");
        }

        User user = stored.getUser();
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new UnauthorizedException("Account is not active");
        }

        String newRefreshToken = jwtService.generateRefreshToken(user);
        stored.setRevoked(true);
        stored.setReplacedBy(hashToken(newRefreshToken));
        refreshTokenRepository.save(stored);
        saveRefreshToken(user, newRefreshToken);

        AuthResponse response = buildAuthResponse(user);
        response.setRefreshToken(newRefreshToken);
        return response;
    }

    public UserResponse verifyToken() {
        return toUserResponse(getCurrentUserEntity());
    }

    @Transactional
    public UserResponse getProfile() {
        return toUserResponse(getCurrentUserEntity());
    }

    @Transactional
    public UserResponse updateProfile(UpdateProfileRequest request) {
        User user = getCurrentUserEntity();
        String email = request.getEmail().trim().toLowerCase();
        if (!email.equals(user.getEmail()) && userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email is already registered");
        }
        if (!request.getMobile().equals(user.getMobile()) && userRepository.existsByMobile(request.getMobile())) {
            throw new DuplicateResourceException("Mobile number is already registered");
        }
        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        user.setEmail(email);
        user.setMobile(request.getMobile());
        return toUserResponse(userRepository.save(user));
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        User user = getCurrentUserEntity();
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        refreshTokenRepository.revokeAllByUserId(user.getId());
    }

    private User getCurrentUserEntity() {
        Long userId = SecurityUtils.getCurrentUserId();
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private AuthResponse buildAuthResponse(User user) {
        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);
        saveRefreshToken(user, refreshToken);

        return AuthResponse.builder()
                .user(toUserResponse(user))
                .token(accessToken)
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtService.getAccessTokenExpirationMs() / 1000)
                .issuedAt(LocalDateTime.now())
                .build();
    }

    private void saveRefreshToken(User user, String rawToken) {
        RefreshToken entity = RefreshToken.builder()
                .user(user)
                .tokenHash(hashToken(rawToken))
                .expiresAt(LocalDateTime.now().plusSeconds(jwtService.getRefreshTokenExpirationMs() / 1000))
                .revoked(false)
                .build();
        refreshTokenRepository.save(entity);
    }

    public static String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public static UserResponse toUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .fullName(user.getFullName().trim())
                .email(user.getEmail())
                .mobile(user.getMobile())
                .role(user.getRole().name())
                .status(user.getStatus().name())
                .emailVerified(user.isEmailVerified())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
