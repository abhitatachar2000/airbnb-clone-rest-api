package com.clone.airbnb.security.interfaces;

import com.clone.airbnb.dto.LoginDTO;
import com.clone.airbnb.dto.UserDTO;
import java.util.Map;

public interface AuthService {
    public UserDTO signUp(UserDTO user, Boolean isAdmin);
    public Map<String, String> login(LoginDTO loginDetails);
    public String refreshToken(String token);
}
