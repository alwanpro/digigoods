package com.example.digigoods.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.digigoods.dto.LoginRequest;
import com.example.digigoods.dto.LoginResponse;
import com.example.digigoods.model.User;
import com.example.digigoods.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

  @Mock
  private AuthenticationManager authenticationManager;

  @Mock
  private JwtService jwtService;

  @Mock
  private UserRepository userRepository;

  @InjectMocks
  private AuthService authService;

  private LoginRequest validLoginRequest;
  private User testUser;
  private String testToken;

  @BeforeEach
  void setUp() {
    validLoginRequest = new LoginRequest("testuser", "password");
    
    testUser = new User();
    testUser.setId(1L);
    testUser.setUsername("testuser");
    testUser.setPassword("encodedPassword");
    
    testToken = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.test.token";
  }

  @Test
  @DisplayName("Given valid credentials, when logging in, "
      + "then return login response with JWT token")
  void givenValidCredentials_whenLoggingIn_thenReturnLoginResponseWithJwtToken() {
    // Arrange
    when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
    when(jwtService.generateToken(1L, "testuser")).thenReturn(testToken);

    // Act
    LoginResponse response = authService.login(validLoginRequest);

    // Assert
    assertNotNull(response);
    assertEquals(testToken, response.getToken());
    assertEquals(1L, response.getUserId());
    assertEquals("testuser", response.getUsername());
    verify(authenticationManager)
        .authenticate(any(UsernamePasswordAuthenticationToken.class));
    verify(userRepository).findByUsername("testuser");
    verify(jwtService).generateToken(1L, "testuser");
  }

  @Test
  @DisplayName("Given invalid credentials, when logging in, then throw AuthenticationException")
  void givenInvalidCredentials_whenLoggingIn_thenThrowAuthenticationException() {
    // Arrange
    when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
        .thenThrow(new BadCredentialsException("Invalid credentials"));

    // Act & Assert
    assertThrows(BadCredentialsException.class, () -> authService.login(validLoginRequest));
    verify(authenticationManager)
        .authenticate(any(UsernamePasswordAuthenticationToken.class));
  }

  @Test
  @DisplayName("Given valid authentication but user not found, when logging in, "
      + "then throw RuntimeException")
  void givenValidAuthenticationButUserNotFound_whenLoggingIn_thenThrowRuntimeException() {
    // Arrange
    when(userRepository.findByUsername("testuser")).thenReturn(Optional.empty());

    // Act & Assert
    RuntimeException exception = assertThrows(RuntimeException.class, 
        () -> authService.login(validLoginRequest));
    assertEquals("User not found", exception.getMessage());
    verify(authenticationManager)
        .authenticate(any(UsernamePasswordAuthenticationToken.class));
    verify(userRepository).findByUsername("testuser");
  }

  @Test
  @DisplayName("Given null username in login request, when logging in, "
      + "then authentication manager handles validation")
  void givenNullUsernameInLoginRequest_whenLoggingIn_thenAuthenticationManagerHandlesValidation() {
    // Arrange
    LoginRequest invalidRequest = new LoginRequest(null, "password");
    when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
        .thenThrow(new BadCredentialsException("Username cannot be null"));

    // Act & Assert
    assertThrows(BadCredentialsException.class, () -> authService.login(invalidRequest));
    verify(authenticationManager)
        .authenticate(any(UsernamePasswordAuthenticationToken.class));
  }

  @Test
  @DisplayName("Given null password in login request, when logging in, "
      + "then authentication manager handles validation")
  void givenNullPasswordInLoginRequest_whenLoggingIn_thenAuthenticationManagerHandlesValidation() {
    // Arrange
    LoginRequest invalidRequest = new LoginRequest("testuser", null);
    when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
        .thenThrow(new BadCredentialsException("Password cannot be null"));

    // Act & Assert
    assertThrows(BadCredentialsException.class, () -> authService.login(invalidRequest));
    verify(authenticationManager)
        .authenticate(any(UsernamePasswordAuthenticationToken.class));
  }

  @Test
  @DisplayName("Given empty username in login request, when logging in, "
      + "then authentication manager handles validation")
  void givenEmptyUsernameInLoginRequest_whenLoggingIn_thenAuthenticationManagerHandlesValidation() {
    // Arrange
    LoginRequest invalidRequest = new LoginRequest("", "password");
    when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
        .thenThrow(new BadCredentialsException("Username cannot be empty"));

    // Act & Assert
    assertThrows(BadCredentialsException.class, () -> authService.login(invalidRequest));
    verify(authenticationManager)
        .authenticate(any(UsernamePasswordAuthenticationToken.class));
  }

  @Test
  @DisplayName("Given empty password in login request, when logging in, "
      + "then authentication manager handles validation")
  void givenEmptyPasswordInLoginRequest_whenLoggingIn_thenAuthenticationManagerHandlesValidation() {
    // Arrange
    LoginRequest invalidRequest = new LoginRequest("testuser", "");
    when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
        .thenThrow(new BadCredentialsException("Password cannot be empty"));

    // Act & Assert
    assertThrows(BadCredentialsException.class, () -> authService.login(invalidRequest));
    verify(authenticationManager)
        .authenticate(any(UsernamePasswordAuthenticationToken.class));
  }

  @Test
  @DisplayName("Given successful authentication, when logging in, "
      + "then create correct authentication token")
  void givenSuccessfulAuthentication_whenLoggingIn_thenCreateCorrectAuthenticationToken() {
    // Arrange
    when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
    when(jwtService.generateToken(1L, "testuser")).thenReturn(testToken);

    // Act
    authService.login(validLoginRequest);

    // Assert
    verify(authenticationManager).authenticate(
        new UsernamePasswordAuthenticationToken("testuser", "password"));
  }

  @Test
  @DisplayName("Given user with different case username, when logging in, "
      + "then handle case sensitivity correctly")
  void givenUserWithDifferentCaseUsername_whenLoggingIn_thenHandleCaseSensitivityCorrectly() {
    // Arrange
    LoginRequest upperCaseRequest = new LoginRequest("TESTUSER", "password");
    when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
        .thenThrow(new BadCredentialsException("User not found"));

    // Act & Assert
    assertThrows(BadCredentialsException.class, () -> authService.login(upperCaseRequest));
  }

  @Test
  @DisplayName("Given authentication succeeds but JWT generation fails, when logging in, "
      + "then propagate exception")
  void givenAuthenticationSucceedsButJwtGenerationFails_whenLoggingIn_thenPropagateException() {
    // Arrange
    when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
    when(jwtService.generateToken(1L, "testuser"))
        .thenThrow(new RuntimeException("JWT generation failed"));

    // Act & Assert
    RuntimeException exception = assertThrows(RuntimeException.class, 
        () -> authService.login(validLoginRequest));
    assertEquals("JWT generation failed", exception.getMessage());
    verify(authenticationManager)
        .authenticate(any(UsernamePasswordAuthenticationToken.class));
    verify(userRepository).findByUsername("testuser");
    verify(jwtService).generateToken(1L, "testuser");
  }
}