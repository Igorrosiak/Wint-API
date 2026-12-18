package com.wint.User.Services;

import com.wint.User.Dtos.AuthenticationRequestDTO;
import com.wint.User.Dtos.AuthenticationResponseDTO;
import com.wint.User.Dtos.RefreshTokenResponseDTO;
import org.springframework.http.ResponseEntity;

public interface AuthenticationService {
    public ResponseEntity<AuthenticationResponseDTO> login(AuthenticationRequestDTO authenticationRequestDTO);
    public ResponseEntity<RefreshTokenResponseDTO> refreshToken(String refreshToken);
}
