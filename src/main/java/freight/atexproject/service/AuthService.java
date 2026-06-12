package freight.atexproject.service;

import freight.atexproject.dtos.LoginRequest;
import freight.atexproject.dtos.RegisterRequest;
import freight.atexproject.dtos.AuthResponse;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    AuthResponse refreshToken(String refreshToken);
}