package com.clone.airbnb.security;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Date;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.clone.airbnb.dto.LoginDTO;
import com.clone.airbnb.dto.UserDTO;
import com.clone.airbnb.entities.UserEntity;
import com.clone.airbnb.enums.Gender;
import com.clone.airbnb.enums.Roles;
import com.clone.airbnb.exceptions.auth.LoginException;
import com.clone.airbnb.exceptions.auth.TokenParsingException;
import com.clone.airbnb.exceptions.auth.TokenRefreshClientException;
import com.clone.airbnb.exceptions.auth.TokenRefreshException;
import com.clone.airbnb.exceptions.auth.UnauthorisedLoginException;
import com.clone.airbnb.exceptions.users.UserCreationException;
import com.clone.airbnb.services.UsersServiceImpl;

import jakarta.persistence.EntityExistsException;

@ExtendWith(MockitoExtension.class)
public class AuthServiceImplTest {

    @Mock
    private UsersServiceImpl usersService;

    @Mock
    private PasswordManager passwordManager;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JWTServiceImpl jwtService;

    @InjectMocks
    private AuthServiceImpl authService;

    // ---------- signUp tests ----------
    @Test
    public void signUpCreatesNewUserSuccessfully() throws Exception {
        UserDTO request = getUserDTO("alice@example.com", "plainPwd123");
        when(passwordManager.encodePassword(request.getPassword())).thenReturn("encodedPwd");

        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        when(usersService.addNewUser(captor.capture())).thenReturn(null);

        UserDTO returned = authService.signUp(request, false);
        Assertions.assertNotNull(returned);
        Assertions.assertEquals(request.getEmail(), returned.getEmail());

        UserEntity saved = captor.getValue();
        Assertions.assertEquals("encodedPwd", saved.getPassword());
        Assertions.assertTrue(saved.getRoles().contains(Roles.USER));
        Assertions.assertFalse(saved.getRoles().contains(Roles.ADMIN));
    }

    @Test
    public void signUpCreatesAdminWhenFlagTrue() throws Exception {
        UserDTO request = getUserDTO("bob@example.com", "pwd");
        when(passwordManager.encodePassword(request.getPassword())).thenReturn("enc");
        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        when(usersService.addNewUser(captor.capture())).thenReturn(null);

        authService.signUp(request, true);
        UserEntity saved = captor.getValue();
        Assertions.assertTrue(saved.getRoles().contains(Roles.ADMIN));
        Assertions.assertFalse(saved.getRoles().contains(Roles.USER));
    }

    @Test
    public void signUpThrowsExceptionWhenEmailAlreadyExists() throws Exception {
        UserDTO request = getUserDTO("existing@example.com", "pwd");
        when(passwordManager.encodePassword(anyString())).thenReturn("encodedPwd");
        when(usersService.addNewUser(any(UserEntity.class))).thenThrow(new EntityExistsException());

        Assertions.assertThrows(EntityExistsException.class, () -> authService.signUp(request, false));
    }

    @Test
    public void signUpWrapsAnyOtherException() throws Exception {
        UserDTO request = getUserDTO("c@example.com", "pwd");
        when(passwordManager.encodePassword(anyString())).thenReturn("enc");
        when(usersService.addNewUser(any(UserEntity.class))).thenThrow(new RuntimeException("oops"));
        Assertions.assertThrows(UserCreationException.class, () -> authService.signUp(request, false));
    }

    @Test
    public void loginReturnsTokenPairsOnSuccess() throws UnauthorisedLoginException, LoginException {
        LoginDTO login = new LoginDTO();
        login.setEmail("john@doe.com");
        login.setPassword("pass");
        UserEntity user = getUserEntity("john@doe.com", "pass");
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(user);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(auth);
        when(jwtService.getAccessToken(user)).thenReturn("access123");
        when(jwtService.getRefreshToken(user)).thenReturn("refresh123");

        Map<String, String> tokens = authService.login(login);
        Assertions.assertEquals("access123", tokens.get("access_token"));
        Assertions.assertEquals("refresh123", tokens.get("refresh_token"));
    }

    @Test
    public void loginThrowsExceptionWhenAuthenticationFails() throws UnauthorisedLoginException, LoginException {
        LoginDTO login = new LoginDTO();
        login.setEmail("x@y.com");
        login.setPassword("pw");
        when(authenticationManager.authenticate(any())).thenThrow(new RuntimeException("invalid"));
        Assertions.assertThrows(LoginException.class, () -> authService.login(login));
    }

    @Test
    public void loginThrowsExceptionIfPrincipalIsNotUserEntity() throws UnauthorisedLoginException, LoginException {
        LoginDTO login = new LoginDTO();
        login.setEmail("someone@x.com");
        login.setPassword("pw");
        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(new Object());
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(auth);
        Assertions.assertThrows(LoginException.class, () -> authService.login(login));
    }

    @Test
    public void loginThrowsUnauthorisedLoginExceptionWhenAuthenticationFails() throws UnauthorisedLoginException, LoginException {
        LoginDTO login = new LoginDTO();
        login.setEmail("bad@ex.com");
        login.setPassword("pw");
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad credentials"));
        Assertions.assertThrows(UnauthorisedLoginException.class, () -> authService.login(login));
    }

    @Test
    public void loginThrowsUnauthorisedLoginExceptionWhenUserNotFound() throws UnauthorisedLoginException, LoginException {
        LoginDTO login = new LoginDTO();
        login.setEmail("notfound@ex.com");
        login.setPassword("pw");
        when(authenticationManager.authenticate(any())).thenThrow(new UsernameNotFoundException("user not found"));
        Assertions.assertThrows(UnauthorisedLoginException.class, () -> authService.login(login));
    }

    @Test
    public void refreshTokenReturnsNewAccessTokenWhenValid() throws TokenRefreshException, TokenRefreshClientException, TokenParsingException {
        String oldToken = "refresh";
        Long id = 5L;
        UserEntity user = getUserEntity("u@u.com", "pw");
        when(jwtService.getTokenExpiry(oldToken)).thenReturn(new Date(System.currentTimeMillis() + 10000));
        when(jwtService.getUserIDFromJwtToken(oldToken)).thenReturn(id);
        when(usersService.findUserById(id)).thenReturn(Optional.of(user));
        when(jwtService.getAccessToken(user)).thenReturn("newAccess");

        Map<String, String> result = authService.refreshToken(oldToken);
        Assertions.assertEquals("newAccess", result.get("accessToken"));
    }

    @Test
    public void refreshTokenThrowsExceptionWhenJwtServiceFails() throws TokenParsingException, TokenRefreshException, TokenRefreshClientException {
        String oldToken = "bad";
        when(jwtService.getTokenExpiry(oldToken)).thenReturn(new Date(System.currentTimeMillis() + 10000));
        when(jwtService.getUserIDFromJwtToken(oldToken)).thenThrow(new RuntimeException("bad token"));
        Assertions.assertThrows(TokenRefreshException.class, () -> { authService.refreshToken(oldToken); });
    }

    @Test
    public void refreshTokenThrowExceptionWhenAccessTokenGenerationFails() throws TokenParsingException, TokenRefreshException, TokenRefreshClientException {
        String oldToken = "refresh";
        Long id = 10L;
        when(jwtService.getTokenExpiry(oldToken)).thenReturn(new Date(System.currentTimeMillis() + 10000));
        when(jwtService.getUserIDFromJwtToken(oldToken)).thenReturn(id);
        when(usersService.findUserById(id)).thenReturn(Optional.empty());
        when(jwtService.getAccessToken(null)).thenThrow(new RuntimeException("no user"));
        Assertions.assertThrows(TokenRefreshException.class, () -> { authService.refreshToken(oldToken); });
    }

    @Test
    public void refreshTokenThrowsExceptionWhenJwtServiceFailsEvenWithValidUser() throws TokenParsingException, TokenRefreshException, TokenRefreshClientException {
        String oldToken = "refresh";
        Long id = 11L;
        UserEntity user = getUserEntity("foo@bar.com", "pw");
        when(jwtService.getTokenExpiry(oldToken)).thenReturn(new Date(System.currentTimeMillis() + 10000));
        when(jwtService.getUserIDFromJwtToken(oldToken)).thenReturn(id);
        when(usersService.findUserById(id)).thenReturn(Optional.of(user));
        when(jwtService.getAccessToken(user)).thenThrow(new RuntimeException("generation error"));
        Assertions.assertThrows(TokenRefreshException.class, () -> { authService.refreshToken(oldToken); });
    }

    @Test
    public void refreshTokenThrowsTokenExpiredWhenRefreshTokenExpired() throws TokenParsingException, TokenRefreshException, TokenRefreshClientException {
        String oldToken = "expiredRefresh";
        when(jwtService.getTokenExpiry(oldToken)).thenReturn(new Date(System.currentTimeMillis() - 10000));
        Assertions.assertThrows(TokenRefreshClientException.class, () -> { authService.refreshToken(oldToken); });
    }

    private static UserDTO getUserDTO(String email, String password) {
        UserDTO dto = new UserDTO();
        dto.setEmail(email);
        dto.setPassword(password);
        dto.setFirstName("First");
        dto.setLastName("Last");
        dto.setDateOfBirth(LocalDate.of(2000, 1, 1));
        dto.setGender(Gender.M);
        return dto;
    }

    private static UserEntity getUserEntity(String mail, String password) {
        return new UserEntity(
                "First",
                "Last",
                LocalDate.of(2000, 1, 1),
                Gender.M,
                mail,
                password,
                Instant.now().toString(),
                new HashSet<>(Set.of(Roles.USER))
        );
    }
}
