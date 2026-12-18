package com.wint.User.Services;

import com.wint.User.Dtos.AuthenticationRequestDTO;
import com.wint.User.Dtos.AuthenticationResponseDTO;
import com.wint.User.Dtos.RefreshTokenResponseDTO;
import com.wint.User.Dtos.UserResponseDTO;
import com.wint.User.Entitys.User;
import com.wint.User.Repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class AuthenticationServiceImpl implements AuthenticationService {
	@Autowired
	private AuthenticationManager authenticationManager;

	@Autowired
	private TokenService tokenService;

	@Autowired
	private TokenStoreService tokenStoreService;

	@Autowired
	UserRepository userRepository;

	@Override
	public ResponseEntity<AuthenticationResponseDTO> login(AuthenticationRequestDTO authenticationRequestDTO) {
		var usernamePassword = new UsernamePasswordAuthenticationToken(
				authenticationRequestDTO.email(),
				authenticationRequestDTO.password()
		);
		var auth = this.authenticationManager.authenticate(usernamePassword);

		var user = (User) auth.getPrincipal();
		var accessToken = tokenService.generateAccessToken(user);
		var refreshToken = tokenService.generateRefreshToken(user);
		tokenStoreService.storeAccessToken(refreshToken, accessToken);

		var userResponse = new UserResponseDTO(
				user.getName(),
				user.getUsername(),
				user.getEmail(),
				user.getPresentation(),
				user.getGithubLink(),
				user.getLinkedinLink(),
				user.getInstagramLink(),
				user.getFacebookLink(),
				user.getTwitterLink()
		);

		return ResponseEntity.ok(new AuthenticationResponseDTO(accessToken, refreshToken, userResponse));
	}

	public ResponseEntity<RefreshTokenResponseDTO> refreshToken(String refreshToken) {
		String accessToken = tokenStoreService.getAccessToken(refreshToken);
		String validAccessToken = tokenService.validateToken(accessToken);

		if (accessToken == null || Objects.equals(validAccessToken, "Invalid or Expired Token")) {
			String email = tokenService.validateToken(refreshToken);

			if (Objects.equals(email, "Invalid or Expired Token")) {
				return ResponseEntity.badRequest().build();
			}

			var user = userRepository.findByEmail(email);
			if (user.isEmpty()) {
				return ResponseEntity.notFound().build();
			}

			accessToken = tokenService.generateAccessToken(user.get());
			tokenStoreService.storeAccessToken(refreshToken, accessToken);
		}

		return ResponseEntity.ok(new RefreshTokenResponseDTO(accessToken));
	}
}
