package com.attendpro.service;

import com.attendpro.config.AppProperties;
import com.attendpro.dto.AuthDtos.*;
import com.attendpro.entity.Classroom;
import com.attendpro.entity.Faculty;
import com.attendpro.entity.RefreshToken;
import com.attendpro.entity.Student;
import com.attendpro.entity.User;
import com.attendpro.exception.ApiException;
import com.attendpro.repository.AttendanceRepositories.RefreshTokenRepository;
import com.attendpro.repository.CoreRepositories.ClassroomRepository;
import com.attendpro.repository.CoreRepositories.FacultyRepository;
import com.attendpro.repository.CoreRepositories.UserRepository;
import com.attendpro.repository.StudentRepository;
import com.attendpro.security.JwtService;
import com.attendpro.security.UserPrincipal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final ClassroomRepository classroomRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AppProperties properties;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(
        UserRepository userRepository,
        RefreshTokenRepository refreshTokenRepository,
        StudentRepository studentRepository,
        FacultyRepository facultyRepository,
        ClassroomRepository classroomRepository,
        PasswordEncoder passwordEncoder,
        JwtService jwtService,
        AppProperties properties
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.classroomRepository = classroomRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.properties = properties;
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = userRepository
            .findByUsernameIgnoreCaseOrEmailIgnoreCase(request.usernameOrEmail().trim(), request.usernameOrEmail().trim())
            .orElseThrow(() -> ApiException.unauthorized("INVALID_CREDENTIALS", "Invalid username or password"));

        if (!user.isActive()) {
            throw ApiException.forbidden("ACCOUNT_DEACTIVATED", "Your account has been deactivated. Contact administration.");
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw ApiException.unauthorized("INVALID_CREDENTIALS", "Invalid username or password");
        }

        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        return issueTokens(user, request.deviceInfo());
    }

    @Transactional
    public AuthResponse refresh(RefreshRequest request) {
        String hash = hashToken(request.refreshToken());
        RefreshToken stored = refreshTokenRepository.findByTokenHash(hash)
            .orElseThrow(() -> ApiException.unauthorized("INVALID_REFRESH_TOKEN", "Refresh token is invalid"));

        if (stored.isRevoked() || stored.getExpiresAt().isBefore(Instant.now())) {
            throw ApiException.unauthorized("EXPIRED_REFRESH_TOKEN", "Session expired. Please log in again.");
        }

        User user = stored.getUser();
        if (!user.isActive()) {
            throw ApiException.forbidden("ACCOUNT_DEACTIVATED", "Account is deactivated");
        }

        stored.setRevoked(true);
        stored.setRevokedAt(Instant.now());
        refreshTokenRepository.save(stored);

        return issueTokens(user, request.deviceInfo());
    }

    @Transactional
    public void logout(Long userId, LogoutRequest request) {
        if (request != null && request.refreshToken() != null && !request.refreshToken().isBlank()) {
            refreshTokenRepository.findByTokenHash(hashToken(request.refreshToken()))
                .ifPresent(rt -> {
                    rt.setRevoked(true);
                    rt.setRevokedAt(Instant.now());
                    refreshTokenRepository.save(rt);
                });
        }
        if (userId != null) {
            List<RefreshToken> tokens = refreshTokenRepository.findByUserIdAndRevokedFalse(userId);
            Instant now = Instant.now();
            for (RefreshToken rt : tokens) {
                rt.setRevoked(true);
                rt.setRevokedAt(now);
            }
            refreshTokenRepository.saveAll(tokens);
        }
    }

    @Transactional(readOnly = true)
    public UserSummary getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "User not found"));
        return toUserSummary(user);
    }

    private AuthResponse issueTokens(User user, String deviceInfo) {
        UserPrincipal principal = new UserPrincipal(user);
        String accessToken = jwtService.generateAccessToken(principal);

        byte[] raw = new byte[48];
        secureRandom.nextBytes(raw);
        String rawRefresh = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);

        RefreshToken rt = new RefreshToken();
        rt.setUser(user);
        rt.setTokenHash(hashToken(rawRefresh));
        rt.setExpiresAt(Instant.now().plusMillis(properties.jwt().refreshExpirationMs()));
        rt.setDeviceInfo(deviceInfo);
        refreshTokenRepository.save(rt);

        return new AuthResponse(
            accessToken,
            rawRefresh,
            "Bearer",
            jwtService.getAccessExpirationSeconds(),
            toUserSummary(user)
        );
    }

    public UserSummary toUserSummary(User user) {
        Long studentId = studentRepository.findByUserId(user.getId()).map(Student::getId).orElse(null);
        Long facultyId = facultyRepository.findByUserId(user.getId()).map(Faculty::getId).orElse(null);
        List<Classroom> crClasses = classroomRepository.findByCrUserIdAndActiveTrue(user.getId());
        Long assignedClassId = crClasses.isEmpty() ? null : crClasses.get(0).getId();
        String assignedClassName = crClasses.isEmpty() ? null : crClasses.get(0).getName() + " (" + crClasses.get(0).getDivision() + ")";

        return new UserSummary(
            user.getId(),
            user.getInstitution().getId(),
            user.getInstitution().getName(),
            user.getUsername(),
            user.getEmail(),
            user.getFullName(),
            user.getPhone(),
            user.getRole(),
            user.isActive(),
            studentId,
            facultyId,
            assignedClassId,
            assignedClassName,
            user.getLastLoginAt()
        );
    }

    private String hashToken(String raw) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
