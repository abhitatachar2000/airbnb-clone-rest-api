package com.clone.airbnb.security.interfaces;

import java.util.Map;

import com.clone.airbnb.dto.LoginDTO;
import com.clone.airbnb.dto.UserDTO;
import com.clone.airbnb.exceptions.auth.TokenExpiredException;

public interface AuthService {
    public UserDTO signUp(UserDTO user, Boolean isAdmin);
    public Map<String, String> login(LoginDTO loginDetails);
    public Map<String, String> refreshToken(String token) throws TokenExpiredException;
}
