package com.example.notes.auth;

import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.example.notes.auth.dto.AuthResponse;
import com.example.notes.auth.dto.RegisterRequest;
import com.example.notes.auth.dto.UserResponse;
import com.example.notes.auth.dto.LoginRequest;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public AuthResponse register(RegisterRequest request) {
        String email = request.email().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyUsedException();
        }
        User user = new User(
                UUID.randomUUID().toString(),
                normalizeDisplayName(request.displayName()),
                email,
                passwordEncoder.encode(request.password()));
        userRepository.save(user);
        String token = jwtService.generateToken(user);
        return new AuthResponse(token, "Bearer",
                new UserResponse(user.getId(), user.getDisplayName(), user.getEmail()));
    }

    /** Nom affiché facultatif : espaces retirés, et null si vide. */
    private String normalizeDisplayName(String displayName) {
        if (displayName == null || displayName.isBlank()) {
            return null;
        }
        return displayName.trim();
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.email().toLowerCase();
        User user = userRepository.findByEmail(email).orElseThrow(() -> new InvalidCredentialsException());
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        String token = jwtService.generateToken(user);

        return new AuthResponse(token, "Bearer",
                new UserResponse(user.getId(), user.getDisplayName(), user.getEmail()));

    }

    public UserResponse getCurrentUser(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new InvalidCredentialsException());
        return new UserResponse(user.getId(), user.getDisplayName(), user.getEmail());
    }
}
