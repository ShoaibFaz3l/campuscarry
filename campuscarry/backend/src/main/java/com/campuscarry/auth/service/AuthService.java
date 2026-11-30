package com.campuscarry.auth.service;

import com.campuscarry.auth.dto.AuthResponse;
import com.campuscarry.auth.dto.LoginRequest;
import com.campuscarry.auth.dto.RefreshTokenRequest;
import com.campuscarry.auth.dto.RegisterRequest;
import com.campuscarry.auth.entity.RefreshToken;
import com.campuscarry.auth.security.CustomUserDetails;
import com.campuscarry.auth.security.JwtTokenProvider;
import com.campuscarry.common.exception.ConflictException;
import com.campuscarry.common.exception.ForbiddenException;
import com.campuscarry.config.AppProperties;
import com.campuscarry.trust.entity.TrustScore;
import com.campuscarry.trust.repository.TrustScoreRepository;
import com.campuscarry.user.entity.Role;
import com.campuscarry.user.entity.RoleName;
import com.campuscarry.user.entity.User;
import com.campuscarry.user.repository.RoleRepository;
import com.campuscarry.user.repository.UserRepository;
import com.campuscarry.user.service.UserService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final TrustScoreRepository trustScoreRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;
    private final UserService userService;
    private final AppProperties.Trust trustProperties;

    public AuthService(UserRepository userRepository,
                        RoleRepository roleRepository,
                        TrustScoreRepository trustScoreRepository,
                        PasswordEncoder passwordEncoder,
                        AuthenticationManager authenticationManager,
                        JwtTokenProvider jwtTokenProvider,
                        RefreshTokenService refreshTokenService,
                        UserService userService,
                        AppProperties.Trust trustProperties) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.trustScoreRepository = trustScoreRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
        this.refreshTokenService = refreshTokenService;
        this.userService = userService;
        this.trustProperties = trustProperties;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("EMAIL_ALREADY_REGISTERED", "An account with this email already exists.");
        }
        if (StringUtils.hasText(request.phone()) && userRepository.existsByPhone(request.phone())) {
            throw new ConflictException("PHONE_ALREADY_REGISTERED", "An account with this phone number already exists.");
        }

        Role studentRole = roleRepository.findByName(RoleName.STUDENT)
                .orElseThrow(() -> new IllegalStateException(
                        "STUDENT role missing — was V1__init_schema.sql's role seed data applied?"));

        User user = User.builder()
                .email(normalizedEmail)
                .phone(StringUtils.hasText(request.phone()) ? request.phone().trim() : null)
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(request.fullName().trim())
                .campusId(StringUtils.hasText(request.campusId()) ? request.campusId().trim() : null)
                .emailVerified(false)
                .phoneVerified(false)
                .active(true)
                .locked(false)
                .roles(new LinkedHashSet<>(Set.of(studentRole)))
                .build();

        User saved = userRepository.save(user);

        TrustScore trustScore = TrustScore.builder()
                .user(saved)
                .score(trustProperties.getInitialScore())
                .totalTasksCompleted(0)
                .totalTasksCancelled(0)
                .totalDisputesLost(0)
                .lastUpdatedAt(Instant.now())
                .build();
        trustScoreRepository.save(trustScore);

        return issueTokens(saved);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();

        // Delegates credential + enabled/locked checks to Spring Security's
        // DaoAuthenticationProvider, which throws BadCredentialsException /
        // LockedException / DisabledException as appropriate — all handled by
        // GlobalExceptionHandler.
        var authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.password()));

        CustomUserDetails principal = (CustomUserDetails) authentication.getPrincipal();
        User user = principal.getUser();

        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        return issueTokens(user);
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        RefreshToken current = refreshTokenService.validate(request.refreshToken());
        User user = current.getUser();

        if (!user.isAuthenticatable()) {
            throw new ForbiddenException("Account is no longer active.");
        }

        JwtTokenProvider.GeneratedRefreshToken rotated = refreshTokenService.rotate(current, user);
        String accessToken = jwtTokenProvider.generateAccessToken(user.getId(), user.getEmail(), roleNames(user));

        return AuthResponse.of(
                accessToken,
                rotated.token(),
                jwtTokenProvider.getAccessTokenTtlSeconds(),
                userService.buildProfileResponse(user)
        );
    }

    @Transactional
    public void logout(RefreshTokenRequest request) {
        RefreshToken token = refreshTokenService.validate(request.refreshToken());
        refreshTokenService.revoke(token);
    }

    @Transactional(readOnly = true)
    public com.campuscarry.user.dto.UserProfileResponse getCurrentUser(UUID userId) {
        return userService.getMyProfile(userId);
    }

    private AuthResponse issueTokens(User user) {
        String accessToken = jwtTokenProvider.generateAccessToken(user.getId(), user.getEmail(), roleNames(user));
        JwtTokenProvider.GeneratedRefreshToken refresh = refreshTokenService.issue(user);

        return AuthResponse.of(
                accessToken,
                refresh.token(),
                jwtTokenProvider.getAccessTokenTtlSeconds(),
                userService.buildProfileResponse(user)
        );
    }

    private Set<String> roleNames(User user) {
        Set<String> names = new LinkedHashSet<>();
        user.getRoles().forEach(r -> names.add(r.getName().name()));
        return names;
    }
}
