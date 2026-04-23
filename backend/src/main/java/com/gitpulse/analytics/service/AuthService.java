package com.gitpulse.analytics.service;

import java.util.Locale;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.gitpulse.analytics.dto.AuthResponse;
import com.gitpulse.analytics.dto.LoginRequest;
import com.gitpulse.analytics.dto.SignupRequest;
import com.gitpulse.analytics.dto.UserProfileResponse;
import com.gitpulse.analytics.entity.UserAccount;
import com.gitpulse.analytics.entity.UserRole;
import com.gitpulse.analytics.exception.BadRequestException;
import com.gitpulse.analytics.repository.UserRepository;
import com.gitpulse.analytics.security.JwtService;
import com.gitpulse.analytics.security.UserPrincipal;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthService(
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        JwtService jwtService,
        AuthenticationManager authenticationManager
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    public AuthResponse signup(SignupRequest request) {
        if (userRepository.findByEmailIgnoreCase(request.email()).isPresent()) {
            throw new BadRequestException("Email already registered");
        }

        UserAccount user = new UserAccount();
        user.setFullName(request.fullName().trim());
        user.setEmail(request.email().trim().toLowerCase(Locale.ROOT));
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(UserRole.valueOf(request.role().trim().toUpperCase(Locale.ROOT)));

        UserAccount saved = userRepository.save(user);
        UserPrincipal principal = UserPrincipal.fromUser(saved);
        String token = jwtService.generateToken(principal);
        return new AuthResponse(token, mapProfile(saved));
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );

        UserAccount user = userRepository.findByEmailIgnoreCase(request.email())
            .orElseThrow(() -> new BadRequestException("Invalid credentials"));

        UserPrincipal principal = UserPrincipal.fromUser(user);
        String token = jwtService.generateToken(principal);
        return new AuthResponse(token, mapProfile(user));
    }

    public UserProfileResponse mapProfile(UserAccount user) {
        return new UserProfileResponse(
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            user.getRole().name(),
            user.getGithubToken() != null && !user.getGithubToken().isBlank()
        );
    }
}
