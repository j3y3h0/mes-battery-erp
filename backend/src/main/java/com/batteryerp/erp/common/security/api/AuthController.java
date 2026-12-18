package com.batteryerp.erp.common.security.api;

import com.batteryerp.erp.common.api.ApiResponse;
import com.batteryerp.erp.common.error.BusinessException;
import com.batteryerp.erp.common.error.ErrorCode;
import com.batteryerp.erp.common.security.AppRole;
import com.batteryerp.erp.common.security.AppUser;
import com.batteryerp.erp.common.security.AppUserRepository;
import com.batteryerp.erp.common.security.JwtService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @PostMapping("/login")
    public ApiResponse<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        AppUser user = appUserRepository
                .findByUsername(request.username())
                .filter(AppUser::isActive)
                .filter(found -> passwordEncoder.matches(request.password(), found.getPasswordHash()))
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_CREDENTIALS));
        return ApiResponse.ok(tokens(user));
    }

    @PostMapping("/refresh")
    public ApiResponse<TokenResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        JwtService.JwtUser jwtUser;
        try {
            jwtUser = jwtService.parseRefreshToken(request.refreshToken());
        } catch (JwtService.InvalidTokenException e) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        AppUser user = appUserRepository
                .findByUsername(jwtUser.username())
                .filter(AppUser::isActive)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
        return ApiResponse.ok(tokens(user));
    }

    private TokenResponse tokens(AppUser user) {
        return new TokenResponse(
                jwtService.createAccessToken(user.getUsername(), user.getRole()),
                jwtService.createRefreshToken(user.getUsername(), user.getRole()),
                user.getUsername(),
                user.getRole());
    }

    public record LoginRequest(
            @NotBlank String username, @NotBlank String password) {}

    public record RefreshRequest(@NotBlank String refreshToken) {}

    public record TokenResponse(String accessToken, String refreshToken, String username, AppRole role) {}
}
