package com.clone.airbnb.security;

import com.clone.airbnb.dto.LoginDTO;
import com.clone.airbnb.dto.UserDTO;
import com.clone.airbnb.entities.UserEntity;
import com.clone.airbnb.enums.Roles;
import com.clone.airbnb.exceptions.auth.TokenExpiredException;
import com.clone.airbnb.exceptions.users.UserCreationException;
import com.clone.airbnb.security.interfaces.AuthService;
import com.clone.airbnb.services.UsersServiceImpl;
import jakarta.persistence.EntityExistsException;
import lombok.RequiredArgsConstructor;
import org.slf4j.LoggerFactory;
import org.slf4j.Logger;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UsersServiceImpl usersService;
    private final PasswordManager passwordManager;
    private final AuthenticationManager authenticationManager;
    private final JWTServiceImpl jwtService;

    private final Logger logger = LoggerFactory.getLogger(getClass());

    @Override
    public UserDTO signUp(UserDTO user, Boolean isAdmin) {
        try {
            UserEntity newUser = convertUserDtoToEntity(user, isAdmin);
            usersService.addNewUser(newUser);
            return user;
        } catch (EntityExistsException e) {
            throw new UserCreationException("User with provided email already exists.");
        }
        catch (Exception e) {
            String error = String.format("Could not signup user with email %s because the following error occurred: %s",
                    user.getEmail(), e.getMessage());
            logger.error(error, e);
            throw new UserCreationException(error);
        }
    }

    @Override
    public Map<String, String> login(LoginDTO loginDetails) {
        try {
            Authentication authentication = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(
                    loginDetails.getEmail(),
                    loginDetails.getPassword()
            ));
            UserEntity user = (UserEntity) authentication.getPrincipal();
            HashMap<String, String> tokenDetails = new HashMap<String, String>();
            tokenDetails.put("access_token", jwtService.getAccessToken(user));
            tokenDetails.put("refresh_token", jwtService.getRefreshToken(user));
            return tokenDetails;
        }
        catch (BadCredentialsException | UsernameNotFoundException e) {
            throw e; // I want to maintain the same exception to return a status 401 for these exception.
        }
        catch (Exception e) {
            String error = String.format("Could not login user %s, the following error occurred: %s.",
                    loginDetails.getEmail(), e.getMessage());
            logger.error(error, e);
            throw new RuntimeException(error);
        }
    }

    @Override
    public Map<String, String> refreshToken(String token) throws TokenExpiredException {
        try {
            if (isRefreshTokenExpired(token)) {
                throw new TokenExpiredException("Refresh token has expired");
            }
            Long userId = jwtService.getUserIDFromJwtToken(token);
            UserEntity userEntity = usersService.findUserById(userId).orElse(null);
            String accessToken = jwtService.getAccessToken(userEntity);
            Map<String, String> accessTokenPayload = new HashMap<>();
            accessTokenPayload.put("accessToken", accessToken);
            return accessTokenPayload;
        } catch (TokenExpiredException e) {
            throw e;
        } catch (Exception e) {
            String error = String.format(
                    "Error generating access token from refresh token. The following error occurred: %s",
                    e.getMessage()
            );
            logger.error(error);
            throw new RuntimeException(error);
        }
    }

    private Boolean isRefreshTokenExpired(String token) {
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
