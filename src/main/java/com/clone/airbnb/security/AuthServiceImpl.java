package com.clone.airbnb.security;

import com.clone.airbnb.dto.LoginDTO;
import com.clone.airbnb.dto.UserDTO;
import com.clone.airbnb.entities.UserEntity;
import com.clone.airbnb.enums.Roles;
import com.clone.airbnb.exceptions.auth.*;
import com.clone.airbnb.exceptions.users.UserCreationException;
import com.clone.airbnb.exceptions.users.UserFetchException;
import com.clone.airbnb.security.interfaces.AuthService;
import com.clone.airbnb.security.interfaces.JWTService;
import com.clone.airbnb.services.interfaces.UserServiceInterface;
import jakarta.persistence.PersistenceException;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.slf4j.LoggerFactory;
import org.slf4j.Logger;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserServiceInterface usersService;
    private final PasswordManager passwordManager;
    private final AuthenticationManager authenticationManager;
    private final JWTService jwtService;
    private final Logger logger = LoggerFactory.getLogger(getClass());

    private final String USER_CREATION_EXCEPTION = "Failed to create a new user %s.";
    private final String LOGIN_FAILED_EXCEPTION_INVALID_USER = "Login for user %s failed. Check your credentials and retry";
    private final String LOGIN_FAILED_EXCEPTION_INTERNAL_ERROR = "Login for user %s failed. An internal server error occurred";
    private final String REFRESH_TOKEN_EXPIRED_EXCEPTION = "Refresh token has expired. Login again to obtain a new pair of access token and refresh token.";
    private final String INVALID_REFRESH_TOKEN_EXCEPTION = "Could not refresh access token using given refresh token. Invalid token provided";
    private final String REFRESH_TOKEN_EXPIRED_UPDATE = "User details have been updated since last login. Please login again to obtain new credentials.";
    private final String TOKEN_REFRESH_CLIENT_EXCEPTION = "Token refresh failed. %s";
    private final String TOKEN_REFRESH_SERVER_EXCEPTION = "Token refresh failed. Internal server error occurred.";

    @Override
    public UserDTO signUp(UserDTO user, Boolean isAdmin) throws Exception {
        try {
            UserEntity newUser = convertUserDtoToEntity(user, isAdmin);
            usersService.addNewUser(newUser);
            return user;
        } catch (UserExistsException | PersistenceException | UserCreationException e) {
            throw e;
        }
        catch (Exception e) {
            logger.error("Could not signup user with email {} because the following error occurred: {}", user.getEmail(), e.getMessage(), e);
            throw new UserCreationException(String.format(USER_CREATION_EXCEPTION, user.getEmail()), e);
        }
    }

    @Override
    public Map<String, String> login(LoginDTO loginDetails) throws UnauthorisedLoginException, LoginException {
        try {
            Authentication authentication = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(
                    loginDetails.getEmail(),
                    loginDetails.getPassword()
            ));
            return getAuthTokens(authentication);
        }
        catch (DisabledException | LockedException | BadCredentialsException | UsernameNotFoundException e) {
            logger.error("Logging in failed for user {} because {}", loginDetails.getEmail(), e.getMessage(), e);
            throw new UnauthorisedLoginException(String.format(LOGIN_FAILED_EXCEPTION_INVALID_USER, loginDetails.getEmail()), e);
        }
        catch (Exception e) {
            logger.error("Logging in failed for user {} because {}", loginDetails.getEmail(), e.getMessage(), e);
            throw new LoginException(String.format(LOGIN_FAILED_EXCEPTION_INTERNAL_ERROR, loginDetails.getEmail()), e);
        }
    }

    private @NonNull HashMap<String, String> getAuthTokens(Authentication authentication) {
        UserEntity user = (UserEntity) authentication.getPrincipal();
        HashMap<String, String> tokenDetails = new HashMap<String, String>();
        tokenDetails.put("access_token", jwtService.getAccessToken(user));
        tokenDetails.put("refresh_token", jwtService.getRefreshToken(user));
        return tokenDetails;
    }

    @Override
    public Map<String, String> refreshToken(String token) throws TokenRefreshException, TokenRefreshClientException {
        try {
            UserEntity userEntity = getUserEntityFromRefreshToken(token);
            String accessToken = jwtService.getAccessToken(userEntity);
            Map<String, String> accessTokenPayload = new HashMap<>();
            accessTokenPayload.put("accessToken", accessToken);
            return accessTokenPayload;
        } catch (TokenExpiredException | TokenParsingException | UserFetchException e) {
            logger.error("Error generating access token from refresh token. The following error occurred: {}", e.getMessage(), e);
            throw new TokenRefreshClientException(String.format(TOKEN_REFRESH_CLIENT_EXCEPTION, e.getMessage()), e);
        } catch (Exception e) {
            logger.error("Error generating access token from refresh token. The following error occurred: {}", e.getMessage(), e);
            throw new TokenRefreshException(TOKEN_REFRESH_SERVER_EXCEPTION, e);
        }
    }

    private @NonNull UserEntity getUserEntityFromRefreshToken(String token) throws TokenParsingException, TokenExpiredException, UserFetchException {
        if (isRefreshTokenExpired(token)) {
            throw new TokenExpiredException(REFRESH_TOKEN_EXPIRED_EXCEPTION);
        }
        Long userId = jwtService.getUserIDFromJwtToken(token);
        UserEntity userEntity = usersService.findUserById(userId).orElse(null);
        if(userEntity == null || !userEntity.isEnabled() ) {
            throw new TokenParsingException(INVALID_REFRESH_TOKEN_EXCEPTION);
        }
        if (!Objects.equals(jwtService.getVersions(token).get("userVersion"), userEntity.getUserVersion()) ||
                !Objects.equals(jwtService.getVersions(token).get("updateVersion"), userEntity.getUpdateVersion())) {
            throw new TokenExpiredException(REFRESH_TOKEN_EXPIRED_UPDATE);
        }
        return userEntity;
    }

    private Boolean isRefreshTokenExpired(String token) throws TokenParsingException {
        Date tokenExpiresAt = jwtService.getTokenExpiry(token);
        Date currentDateTime = new Date();

        if (currentDateTime.after(tokenExpiresAt)) {
            return true;
        }

        return false;
    }

    private UserEntity convertUserDtoToEntity(UserDTO user, Boolean isAdmin) {

        logger.info(String.format("Creating the user entity with permissions: %s", isAdmin ? "Admin" : "User"));
        String encodedPassword = passwordManager.encodePassword(user.getPassword());

        return new UserEntity(
                user.getFirstName(),
                user.getLastName(),
                user.getDateOfBirth(),
                user.getGender(),
                user.getEmail(),
                encodedPassword,
                Instant.now().toString(),
                isAdmin == true ? new HashSet<>(Set.of(Roles.ADMIN)) : new HashSet<>(Set.of(Roles.USER))
        );

    }
}
