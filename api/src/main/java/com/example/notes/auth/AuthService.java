package com.example.notes.auth;

import com.example.notes.auth.dto.LoginRequest;
import com.example.notes.auth.dto.RegisterRequest;
import com.example.notes.auth.dto.UpdateProfileRequest;
import com.example.notes.auth.dto.UserResponse;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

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

    /** Crée le compte et renvoie le JWT (pour le cookie) avec l'utilisateur. */
    public AuthResult register(RegisterRequest request) {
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
        return new AuthResult(jwtService.generateToken(user), toUserResponse(user));
    }

    /** Nom affiché facultatif : espaces retirés, et null si vide. */
    private String normalizeDisplayName(String displayName) {
        if (displayName == null || displayName.isBlank()) {
            return null;
        }
        return displayName.trim();
    }

    /**
     * Vérifie les identifiants et renvoie le JWT (pour le cookie) avec
     * l'utilisateur.
     */
    public AuthResult login(LoginRequest request) {
        String email = request.email().toLowerCase();
        User user = userRepository.findByEmail(email).orElseThrow(() -> new InvalidCredentialsException());
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }
        return new AuthResult(jwtService.generateToken(user), toUserResponse(user));
    }

    public UserResponse getCurrentUser(String userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new InvalidCredentialsException());
        return toUserResponse(user);
    }

    private UserResponse toUserResponse(User user) {
        return new UserResponse(user.getId(), user.getDisplayName(), user.getEmail());
    }

    public UserResponse updateCurrentUser(String userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId).orElseThrow(() -> new InvalidCredentialsException());
        user.setDisplayName(normalizeDisplayName(request.displayName()));
        userRepository.save(user);
        return toUserResponse(user);
    }
}
