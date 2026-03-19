package com.ticketwave.service;

import com.ticketwave.dto.request.LoginRequest;
import com.ticketwave.dto.request.RegisterRequest;
import com.ticketwave.dto.response.AuthResponse;
import com.ticketwave.entity.User;
import com.ticketwave.enums.Role;
import com.ticketwave.exception.BookingConflictException;
import com.ticketwave.repository.UserRepository;
import com.ticketwave.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtUtil jwtUtil;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private UserDetailsService userDetailsService;

    @InjectMocks
    private AuthService authService;

    private RegisterRequest registerRequest;

    @BeforeEach
    void setUp() {
        registerRequest = RegisterRequest.builder()
                .username("newuser")
                .password("pass123")
                .email("newuser@test.com")
                .build();
    }

    @Test
    void register_withValidRequest_shouldReturnAuthResponse() {
        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(userRepository.existsByEmail("newuser@test.com")).thenReturn(false);
        when(passwordEncoder.encode("pass123")).thenReturn("hashed_pass");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        org.springframework.security.core.userdetails.UserDetails ud =
                org.springframework.security.core.userdetails.User.builder()
                        .username("newuser").password("hashed_pass").authorities(java.util.Collections.emptyList()).build();
        when(userDetailsService.loadUserByUsername("newuser")).thenReturn(ud);
        when(jwtUtil.generateToken(ud)).thenReturn("mock-token");

        AuthResponse response = authService.register(registerRequest);

        assertThat(response.getToken()).isEqualTo("mock-token");
        assertThat(response.getUsername()).isEqualTo("newuser");
        assertThat(response.getRole()).isEqualTo("CUSTOMER");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void register_withDuplicateUsername_shouldThrowConflict() {
        when(userRepository.existsByUsername("newuser")).thenReturn(true);
        assertThatThrownBy(() -> authService.register(registerRequest))
                .isInstanceOf(BookingConflictException.class)
                .hasMessageContaining("Username already taken");
    }

    @Test
    void register_withDuplicateEmail_shouldThrowConflict() {
        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(userRepository.existsByEmail("newuser@test.com")).thenReturn(true);
        assertThatThrownBy(() -> authService.register(registerRequest))
                .isInstanceOf(BookingConflictException.class)
                .hasMessageContaining("Email already registered");
    }

    @Test
    void register_withExplicitAdminRole_shouldSetAdminRole() {
        registerRequest.setRole("ADMIN");
        when(userRepository.existsByUsername(any())).thenReturn(false);
        when(userRepository.existsByEmail(any())).thenReturn(false);
        when(passwordEncoder.encode(any())).thenReturn("hash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            assertThat(u.getRole()).isEqualTo(Role.ADMIN);
            return u;
        });
        org.springframework.security.core.userdetails.UserDetails ud =
                org.springframework.security.core.userdetails.User.builder()
                        .username("newuser").password("hash").authorities(java.util.Collections.emptyList()).build();
        when(userDetailsService.loadUserByUsername(any())).thenReturn(ud);
        when(jwtUtil.generateToken(any())).thenReturn("tok");

        AuthResponse res = authService.register(registerRequest);
        assertThat(res.getRole()).isEqualTo("ADMIN");
    }

    @Test
    void login_withValidCredentials_shouldReturnAuthResponse() {
        User user = User.builder().username("existinguser").passwordHash("hash")
                .email("e@test.com").role(Role.CUSTOMER).build();

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(null);
        org.springframework.security.core.userdetails.UserDetails ud =
                org.springframework.security.core.userdetails.User.builder()
                        .username("existinguser").password("hash").authorities(java.util.Collections.emptyList()).build();
        when(userDetailsService.loadUserByUsername("existinguser")).thenReturn(ud);
        when(jwtUtil.generateToken(ud)).thenReturn("login-token");
        when(userRepository.findByUsername("existinguser")).thenReturn(Optional.of(user));

        LoginRequest req = LoginRequest.builder().username("existinguser").password("pass").build();
        AuthResponse response = authService.login(req);

        assertThat(response.getToken()).isEqualTo("login-token");
        assertThat(response.getUsername()).isEqualTo("existinguser");
    }
}
