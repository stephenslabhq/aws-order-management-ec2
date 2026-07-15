package com.chamtech.orders.auth.application;

import com.chamtech.orders.auth.api.LoginRequest;
import com.chamtech.orders.auth.api.LoginResponse;
import com.chamtech.orders.auth.security.JwtService;
import com.chamtech.orders.shared.error.ApiException;
import com.chamtech.orders.user.persistence.UserEntity;
import com.chamtech.orders.user.persistence.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final JwtService jwtService;

    public AuthService(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            JwtService jwtService
    ) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest request) {
        String username = request.username().trim().toLowerCase();
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(username, request.password())
            );
        } catch (AuthenticationException exception) {
            throw authenticationFailed();
        }

        UserEntity user = userRepository.findByUsernameIgnoreCase(username)
                .filter(UserEntity::isActive)
                .orElseThrow(this::authenticationFailed);
        String token = jwtService.generateToken(user);
        return new LoginResponse(
                token,
                "Bearer",
                jwtService.getAccessTokenExpirationSeconds(),
                user.getUsername(),
                user.getRole()
        );
    }

    private ApiException authenticationFailed() {
        return new ApiException("AUTHENTICATION_FAILED", "Invalid username or password", HttpStatus.UNAUTHORIZED);
    }
}
