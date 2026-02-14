package com.ecommerce.users.Service.Impl;

import com.ecommerce.users.Entity.Otp;
import com.ecommerce.users.Entity.User;
import com.ecommerce.users.Model.UserModel;
import com.ecommerce.users.Repository.OtpRepository;
import com.ecommerce.users.Repository.UserRepository;
import com.ecommerce.users.Service.UserService;
import com.ecommerce.users.Utilities.CommonUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;

@Service
public class UserServiceImpl implements UserService {

    public static final ObjectMapper objectMapper = new ObjectMapper();

    private final UserRepository userRepository;

    private final AuthenticationGenerationService authenticationGenerationService;

    private final PasswordEncoder passwordEncoder;

    private final OtpRepository otpRepository;

    private final MailSendService mailSendService;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);

    public UserServiceImpl(UserRepository userRepository, AuthenticationGenerationService authenticationGenerationService, PasswordEncoder passwordEncoder, OtpRepository otpRepository, MailSendService mailSendService) {
        this.userRepository = userRepository;
        this.authenticationGenerationService = authenticationGenerationService;
        this.passwordEncoder = passwordEncoder;
        this.otpRepository = otpRepository;
        this.mailSendService = mailSendService;
    }

    @Override
    public ResponseEntity<?> userRegistration(UserModel userModel) {
        try {
            Timestamp now = new Timestamp(System.currentTimeMillis());
            User userEntity = objectMapper.convertValue(userModel, User.class);
            userEntity.setPassword(passwordEncoder.encode(userEntity.getPassword()));
            userEntity.setCreatedDate(now);
            userEntity.setLastModifiedDate(now);
            userRepository.save(userEntity);
            return ResponseEntity.ok("User registered successfully");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Registration failed: " + e.getMessage());
        }
    }

    @Override
    public ResponseEntity<?> userLogin(UserModel userModel) {
        try {
            if (userModel == null || CommonUtils.isNullOrEmpty(userModel.getEmail())) {
                return ResponseEntity.badRequest().body("Email is required");
            }
            User userEntity = userRepository.findByEmail(userModel.getEmail());
            if (userEntity == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid credentials");
            }
            boolean hasPassword = !CommonUtils.isNullOrEmpty(userModel.getPassword());
            boolean hasOtp = !CommonUtils.isNullOrEmpty(userModel.getOtp());

            if (hasPassword) {
                return handlePasswordLogin(userModel, userEntity);
            }
            if (hasOtp) {
                return handleOtpLogin(userModel, userEntity);
            }
            return ResponseEntity.badRequest()
                    .body("Please provide password or OTP along with email");

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Login failed: " + e.getMessage());
        }
    }

    private ResponseEntity<?> handlePasswordLogin(UserModel userModel, User userEntity) {
        boolean passwordOk = passwordEncoder.matches(userModel.getPassword(), userEntity.getPassword());

        if (!passwordOk) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid credentials");
        }

        return ResponseEntity.ok(buildTokenResponse(userEntity));
    }

    @Transactional
    private ResponseEntity<?> handleOtpLogin(UserModel userModel, User userEntity) {
        Otp otpEntity = otpRepository.findTopByEmailOrderByCreatedAtDesc(userModel.getEmail()).orElse(null);
        if (otpEntity == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("OTP not found. Please request a new OTP.");
        }
        if (Boolean.TRUE.equals(otpEntity.getIsConsumed())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("OTP already used. Please request a new OTP.");
        }
        Timestamp now = new Timestamp(System.currentTimeMillis());
        if (otpEntity.getExpiresAt() == null || otpEntity.getExpiresAt().before(now)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("OTP expired. Please request a new OTP.");
        }
        final int MAX_ATTEMPTS = 3;
        int attempts = otpEntity.getAttempts() == null ? 0 : otpEntity.getAttempts();
        if (attempts >= MAX_ATTEMPTS) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body("Too many invalid attempts. Please request a new OTP.");
        }
        boolean otpMatches = passwordEncoder.matches(userModel.getOtp(), otpEntity.getOtp());
        if (!otpMatches) {
            otpEntity.setAttempts(attempts + 1);
            otpRepository.save(otpEntity);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Invalid OTP. Please try again.");
        }
        otpEntity.setIsConsumed(true);
        otpRepository.save(otpEntity);
        return ResponseEntity.ok(buildTokenResponse(userEntity));
    }

    private Map<String, String> buildTokenResponse(User userEntity) {
        String accessToken = authenticationGenerationService.generateAccessToken(
                userEntity.getUserId(),
                userEntity.getEmail(),
                "Default_user",
                userEntity.getUserName()
        );

        String refreshToken = authenticationGenerationService.generateRefreshToken(userEntity.getUserId());

        return Map.of(
                "accessToken", accessToken,
                "refreshToken", refreshToken
        );
    }

    @Transactional
    public ResponseEntity<?> generateOtpAndSendEmail(String email) {

        if (email == null || email.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Email is required");
        }
        Instant now = Instant.now();
        Otp existing = otpRepository.findTopByEmailOrderByCreatedAtDesc(email).orElse(null);
        if (existing != null && !Boolean.TRUE.equals(existing.getIsConsumed())
                && existing.getExpiresAt() != null
                && existing.getExpiresAt().toInstant().isAfter(now)) {

            Instant created = existing.getCreatedDate() != null
                    ? LocalDateTime.ofInstant(existing.getCreatedDate().toInstant(), ZoneId.systemDefault())
                    .atZone(ZoneId.systemDefault())
                    .toInstant()
                    : Instant.now().minusSeconds(9999);
            if (created.plus(RESEND_COOLDOWN).isAfter(now)) {
                long secondsLeft = Duration.between(now, created.plus(RESEND_COOLDOWN)).getSeconds();
                return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(
                        Map.of("message", "OTP already sent. Please wait before requesting again.",
                                "retryAfterSeconds", String.valueOf(secondsLeft))
                );
            }
            String otp = generateOtp6Digit();
            existing.setOtp(passwordEncoder.encode(otp));
            existing.setCreatedDate(Timestamp.from(now));
            existing.setExpiresAt(Timestamp.from(now.plus(Duration.ofMinutes(3))));
            existing.setAttempts(0);
            existing.setIsConsumed(false);

            otpRepository.save(existing);

            return ResponseEntity.status(HttpStatus.ACCEPTED)
                    .body("OTP re-sent successfully. Valid for 3 minutes.");
        }
        if (existing != null) {
            otpRepository.delete(existing);
        }
        String otp = generateOtp6Digit();
        Otp otpEntity = new Otp();
        otpEntity.setEmail(email);
        otpEntity.setOtp(passwordEncoder.encode(otp));
        otpEntity.setCreatedDate(Timestamp.from(now));
        otpEntity.setExpiresAt(Timestamp.from(now.plus(Duration.ofMinutes(3))));
        otpEntity.setIsConsumed(false);
        otpEntity.setAttempts(0);
        otpRepository.save(otpEntity);
        mailSendService.sendOtpEmail(email,otp);
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body("OTP sent successfully. Valid for 3 minutes.");
    }

    private String generateOtp6Digit() {
        int otp = 100_000 + SECURE_RANDOM.nextInt(900_000);
        return String.valueOf(otp);
    }

}
