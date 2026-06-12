package freight.atexproject;


import freight.atexproject.dtos.RegisterRequest;
import freight.atexproject.dtos.AuthResponse;
import freight.atexproject.dtos.UserResponse;
import freight.atexproject.entity.User;
import freight.atexproject.enums.Role;
import freight.atexproject.enums.UserStatus;
import freight.atexproject.exceptions.BusinessException;
import freight.atexproject.exceptions.DuplicateResourceException;
import freight.atexproject.mapper.UserMapper;
import freight.atexproject.repository.UserRepository;
import freight.atexproject.dtos.LoginRequest;
import freight.atexproject.security.JwtService;
import freight.atexproject.service.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService Tests")
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthServiceImpl authService;

    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;
    private User user;
    private UserResponse userResponse;

    @BeforeEach
    void setUp() {
        registerRequest = RegisterRequest.builder()
                .firstName("John")
                .lastName("Doe")
                .email("john.doe@example.com")
                .password("Password@123")
                .role(Role.BUYER)
                .companyName("ACME Corp")
                .build();

        loginRequest = LoginRequest.builder()
                .email("john.doe@example.com")
                .password("Password@123")
                .build();

//        user = User.builder()
//                .firstName("John")
//                .lastName("Doe")
//                .email("john.doe@example.com")
//                .password("encodedPassword")
//                .role(Role.BUYER)
//                .status(UserStatus.ACTIVE)
//                .build();

        userResponse = new UserResponse(
                UUID.randomUUID(),
                "John",
                "Doe",
                "john.doe@example.com",
                Role.BUYER,
                UserStatus.ACTIVE,
                "ACME Corp",
                null,
                LocalDateTime.now(),
                LocalDateTime.now()
        );
    }

    @Nested
    @DisplayName("register()")
    class RegisterTests {

        @Test
        @DisplayName("Should register user successfully")
        void shouldRegisterUserSuccessfully() {
            given(userRepository.existsByEmail(registerRequest.email())).willReturn(false);
            given(userMapper.toEntity(registerRequest)).willReturn(user);
            given(passwordEncoder.encode(registerRequest.password())).willReturn("encodedPassword");
            given(userRepository.save(any(User.class))).willReturn(user);
            given(userMapper.toResponse(user)).willReturn(userResponse);
            given(jwtService.generateToken(user)).willReturn("access-token");
            given(jwtService.generateRefreshToken(user)).willReturn("refresh-token");
            given(jwtService.getExpirationTime()).willReturn(86400000L);

            AuthResponse response = authService.register(registerRequest);

            assertThat(response).isNotNull();
            assertThat(response.accessToken()).isEqualTo("access-token");
            assertThat(response.refreshToken()).isEqualTo("refresh-token");
            assertThat(response.tokenType()).isEqualTo("Bearer");
            assertThat(response.user()).isEqualTo(userResponse);

            then(userRepository).should().save(any(User.class));
            then(passwordEncoder).should().encode(registerRequest.password());
        }

        @Test
        @DisplayName("Should throw DuplicateResourceException when email already exists")
        void shouldThrowExceptionWhenEmailAlreadyExists() {
            given(userRepository.existsByEmail(registerRequest.email())).willReturn(true);

            assertThatThrownBy(() -> authService.register(registerRequest))
                    .isInstanceOf(DuplicateResourceException.class)
                    .hasMessageContaining("email");

            then(userRepository).should(never()).save(any(User.class));
        }
    }

    @Nested
    @DisplayName("login()")
    class LoginTests {

        @Test
        @DisplayName("Should login user successfully")
        void shouldLoginSuccessfully() {
            given(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                    .willReturn(null);
            given(userRepository.findByEmail(loginRequest.email())).willReturn(Optional.of(user));
            given(jwtService.generateToken(user)).willReturn("access-token");
            given(jwtService.generateRefreshToken(user)).willReturn("refresh-token");
            given(jwtService.getExpirationTime()).willReturn(86400000L);
            given(userMapper.toResponse(user)).willReturn(userResponse);

            AuthResponse response = authService.login(loginRequest);

            assertThat(response).isNotNull();
            assertThat(response.accessToken()).isEqualTo("access-token");
            assertThat(response.user().email()).isEqualTo("john.doe@example.com");
        }

        @Test
        @DisplayName("Should throw BadCredentialsException on invalid credentials")
        void shouldThrowExceptionOnBadCredentials() {
            given(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                    .willThrow(new BadCredentialsException("Bad credentials"));

            assertThatThrownBy(() -> authService.login(loginRequest))
                    .isInstanceOf(BadCredentialsException.class);
        }
    }

    @Nested
    @DisplayName("refreshToken()")
    class RefreshTokenTests {

        @Test
        @DisplayName("Should refresh token successfully")
        void shouldRefreshTokenSuccessfully() {
            String refreshToken = "valid-refresh-token";

            given(jwtService.extractUsername(refreshToken)).willReturn("john.doe@example.com");
            given(userRepository.findByEmail("john.doe@example.com")).willReturn(Optional.of(user));
            given(jwtService.isTokenValid(refreshToken, user)).willReturn(true);
            given(jwtService.generateToken(user)).willReturn("new-access-token");
            given(jwtService.generateRefreshToken(user)).willReturn("new-refresh-token");
            given(jwtService.getExpirationTime()).willReturn(86400000L);
            given(userMapper.toResponse(user)).willReturn(userResponse);

            AuthResponse response = authService.refreshToken(refreshToken);

            assertThat(response.accessToken()).isEqualTo("new-access-token");
            assertThat(response.refreshToken()).isEqualTo("new-refresh-token");
        }

        @Test
        @DisplayName("Should throw BusinessException when refresh token is invalid")
        void shouldThrowExceptionOnInvalidRefreshToken() {
            String invalidToken = "invalid-token";

            given(jwtService.extractUsername(invalidToken)).willReturn("john.doe@example.com");
            given(userRepository.findByEmail("john.doe@example.com")).willReturn(Optional.of(user));
            given(jwtService.isTokenValid(invalidToken, user)).willReturn(false);

            assertThatThrownBy(() -> authService.refreshToken(invalidToken))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("invalid or expired");
        }
    }
}