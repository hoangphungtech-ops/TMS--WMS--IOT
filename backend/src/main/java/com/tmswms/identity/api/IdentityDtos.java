package com.tmswms.identity.api;

import com.tmswms.identity.domain.Role;
import com.tmswms.identity.domain.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.Set;
import java.util.stream.Collectors;

public final class IdentityDtos {

    private IdentityDtos() {}

    public record LoginRequest(
            @NotBlank String username,
            @NotBlank String password
    ) {}

    public record LoginResponse(
            String accessToken,
            long expiresIn,
            UserResponse user
    ) {}

    public record CreateUserRequest(
            @NotBlank @Size(min = 3, max = 60) String username,
            @NotBlank @Email @Size(max = 120) String email,
            @NotBlank @Size(min = 8, max = 100) String password,
            @NotBlank @Size(max = 120) String fullName,
            @Size(max = 30) String phone,
            @NotEmpty Set<String> roleCodes
    ) {}

    public record UpdateUserStatusRequest(boolean active) {}

    public record UpdateUserRolesRequest(@NotEmpty Set<String> roleCodes) {}

    public record RoleResponse(Long id, String code, String name, String description) {
        public static RoleResponse from(Role role) {
            return new RoleResponse(role.getId(), role.getCode(), role.getName(), role.getDescription());
        }
    }

    public record UserResponse(
            Long id,
            String username,
            String email,
            String fullName,
            String phone,
            boolean active,
            Set<String> roles,
            Instant lastLoginAt,
            Instant createdAt
    ) {
        public static UserResponse from(User u) {
            return new UserResponse(
                    u.getId(),
                    u.getUsername(),
                    u.getEmail(),
                    u.getFullName(),
                    u.getPhone(),
                    u.isActive(),
                    u.getRoles().stream().map(Role::getCode).collect(Collectors.toCollection(java.util.TreeSet::new)),
                    u.getLastLoginAt(),
                    u.getCreatedAt()
            );
        }
    }
}
