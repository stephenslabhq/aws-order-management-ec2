package com.chamtech.orders.auth.application;

import com.chamtech.orders.auth.api.LoginRequest;
import com.chamtech.orders.auth.api.LoginResponse;
import com.chamtech.orders.auth.security.JwtService;
import com.chamtech.orders.shared.error.ApiException;
import com.chamtech.orders.user.domain.UserRole;
import com.chamtech.orders.user.persistence.UserEntity;
import com.chamtech.orders.user.persistence.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private UserRepository userRepository;
    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(authenticationManager, userRepository, jwtService);
    }

    @Test
    void returnsAccessTokenForValidCredentials() {
        UserEntity user = new UserEntity("admin", "encoded", UserRole.ADMIN);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(userRepository.findByUsernameIgnoreCase("admin")).thenReturn(Optional.of(user));
        when(jwtService.generateToken(user)).thenReturn("synthetic.jwt.token");
        when(jwtService.getAccessTokenExpirationSeconds()).thenReturn(3600L);

        LoginResponse response = authService.login(new LoginRequest("ADMIN", "valid-password"));

        assertThat(response.accessToken()).isEqualTo("synthetic.jwt.token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.username()).isEqualTo("admin");
        assertThat(response.role()).isEqualTo(UserRole.ADMIN);
    }

    @Test
    void rejectsInvalidCredentialsWithoutLeakingDetails() {
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("internal authentication detail"));

        assertThatThrownBy(() -> authService.login(new LoginRequest("admin", "wrong-password")))
                .isInstanceOfSatisfying(ApiException.class, exception -> {
                    assertThat(exception.getCode()).isEqualTo("AUTHENTICATION_FAILED");
                    assertThat(exception.getMessage()).isEqualTo("Invalid username or password");
                });
    }
}

