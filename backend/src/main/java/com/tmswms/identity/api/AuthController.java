package com.tmswms.identity.api;

import com.tmswms.identity.api.IdentityDtos.*;
import com.tmswms.identity.application.IdentityService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final IdentityService identityService;

    public AuthController(IdentityService identityService) {
        this.identityService = identityService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return identityService.login(request);
    }

    @GetMapping("/me")
    public UserResponse me(Authentication authentication) {
        return identityService.me(authentication.getName());
    }
}
