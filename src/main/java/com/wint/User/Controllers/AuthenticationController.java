package com.wint.User.Controllers;

import com.wint.User.Dtos.AuthenticationRequestDTO;
import com.wint.User.Dtos.AuthenticationResponseDTO;
import com.wint.User.Dtos.RefreshTokenResponseDTO;
import com.wint.User.Services.AuthenticationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@CrossOrigin(origins = "http://localhost:3000")
@RequestMapping("auth")
public class AuthenticationController {
  @Autowired
  AuthenticationService authenticationService;

  @PostMapping("/")
  public ResponseEntity<AuthenticationResponseDTO> login(
    @RequestBody @Valid AuthenticationRequestDTO authenticationRequestDTO
  ) {
    return authenticationService.login(authenticationRequestDTO);
  }

  @GetMapping("/{refreshToken}")
  public ResponseEntity<RefreshTokenResponseDTO> refreshToken(
          @PathVariable String refreshToken
  ) {
    return authenticationService.refreshToken(refreshToken);
  }
}
