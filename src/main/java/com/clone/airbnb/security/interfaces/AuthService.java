package com.clone.airbnb.security.interfaces;

import java.util.Map;

import com.clone.airbnb.dto.LoginDTO;
import com.clone.airbnb.dto.UserDTO;
import com.clone.airbnb.exceptions.auth.LoginException;
import com.clone.airbnb.exceptions.auth.TokenRefreshClientException;
import com.clone.airbnb.exceptions.auth.TokenRefreshException;
import com.clone.airbnb.exceptions.auth.UnauthorisedLoginException;

public interface AuthService {
    public UserDTO signUp(UserDTO user, Boolean isAdmin) throws Exception;
    public Map<String, String> login(LoginDTO loginDetails) throws UnauthorisedLoginException, LoginException;
    public Map<String, String> refreshToken(String token) throws TokenRefreshException, TokenRefreshClientException;
}
