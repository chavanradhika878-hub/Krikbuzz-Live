package com.krikbuzz.backend.service;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.krikbuzz.backend.dto.AuthResponse;
import com.krikbuzz.backend.dto.LoginRequest;
import com.krikbuzz.backend.dto.SignupRequest;
import com.krikbuzz.backend.entity.User;
import com.krikbuzz.backend.repository.UserRepository;
import com.krikbuzz.backend.security.JwtService;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse signup(SignupRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        }

        User user = new User();
        user.setEmail(email);
        user.setName(request.name().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(User.Role.FAN);
        userRepository.save(user);

        return createResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email().trim().toLowerCase())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        return createResponse(user);
    }

    private AuthResponse createResponse(User user) {
        Map<String, Object> responseUser = new LinkedHashMap<>();
        responseUser.put("id", user.getId());
        responseUser.put("email", user.getEmail());
        responseUser.put("name", user.getName());
        responseUser.put("role", user.getRole().name());

        return new AuthResponse(
            jwtService.generateToken(user.getEmail(), user.getRole().name()),
            responseUser);
    }
}
