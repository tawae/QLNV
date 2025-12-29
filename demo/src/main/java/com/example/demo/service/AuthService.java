package com.example.demo.service;

import com.example.demo.dto.AuthResponse;
import com.example.demo.dto.LoginRequest;
import com.example.demo.dto.RegisterRequest;
import com.example.demo.exception.DuplicateResourceException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.model.Account;
import com.example.demo.repository.AccountRepository;
import com.example.demo.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

        private final AccountRepository accountRepository;
        private final PasswordEncoder passwordEncoder;
        private final JwtService jwtService;
        private final AuthenticationManager authenticationManager;

        @Transactional
        public AuthResponse register(RegisterRequest request) {
                log.info("Attempting to register new user with email: {}", request.getEmail());

                if (accountRepository.findByEmail(request.getEmail()).isPresent()) {
                        log.warn("Registration failed - Email already exists: {}", request.getEmail());
                        throw new DuplicateResourceException("Email đã tồn tại trong hệ thống");
                }

                try {
                        // Create Account ONLY (no company creation)
                        Account account = Account.builder()
                                        .email(request.getEmail())
                                        .password(passwordEncoder.encode(request.getPassword()))
                                        .fullName(request.getFullName())
                                        .phone(request.getPhone())
                                        .status("Active")
                                        .build();
                        account = accountRepository.save(account);
                        log.info("Account created successfully - ID: {}, Email: {}", account.getId(),
                                        account.getEmail());

                        // Generate tokens
                        String jwtToken = jwtService.generateToken(account);
                        String refreshToken = jwtService.generateRefreshToken(account);

                        log.info("Registration completed successfully for email: {}", request.getEmail());
                        return AuthResponse.builder()
                                        .accountId(account.getId())
                                        .fullName(account.getFullName())
                                        .token(jwtToken)
                                        .refreshToken(refreshToken)
                                        .role("USER")
                                        .build();

                } catch (Exception e) {
                        log.error("Error during registration for email: {}", request.getEmail(), e);
                        throw e;
                }
        }

        public AuthResponse login(LoginRequest request) {
                log.info("Processing login request for email: {}", request.getEmail());

                authenticationManager.authenticate(
                                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));

                Account account = accountRepository.findByEmail(request.getEmail())
                                .orElseThrow(() -> {
                                        log.warn("Login failed - Account not found: {}", request.getEmail());
                                        return new ResourceNotFoundException("Tài khoản không tồn tại");
                                });

                String jwtToken = jwtService.generateToken(account);
                String refreshToken = jwtService.generateRefreshToken(account);

                log.info("Login successful for email: {}", request.getEmail());
                return AuthResponse.builder()
                                .accountId(account.getId())
                                .fullName(account.getFullName())
                                .token(jwtToken)
                                .refreshToken(refreshToken)
                                .role("USER")
                                .build();
        }

        public AuthResponse refreshToken(String refreshToken) {
                String email = jwtService.extractUsername(refreshToken);

                if (email == null) {
                        throw new RuntimeException("Invalid refresh token");
                }

                Account account = accountRepository.findByEmail(email)
                                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

                if (!jwtService.isTokenValid(refreshToken, account)) {
                        throw new RuntimeException("Invalid refresh token");
                }

                String newAccessToken = jwtService.generateToken(account);
                String newRefreshToken = jwtService.generateRefreshToken(account);

                return AuthResponse.builder()
                                .accountId(account.getId())
                                .fullName(account.getFullName())
                                .token(newAccessToken)
                                .refreshToken(newRefreshToken)
                                .role("USER")
                                .build();
        }
}
