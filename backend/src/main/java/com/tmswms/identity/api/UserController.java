package com.tmswms.identity.api;

import com.tmswms.common.api.PageResponse;
import com.tmswms.identity.api.IdentityDtos.*;
import com.tmswms.identity.application.IdentityService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final IdentityService identityService;

    public UserController(IdentityService identityService) {
        this.identityService = identityService;
    }

    @GetMapping("/users")
    public PageResponse<UserResponse> listUsers(@PageableDefault(size = 20) Pageable pageable) {
        return identityService.listUsers(pageable);
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createUser(@Valid @RequestBody CreateUserRequest request) {
        return identityService.createUser(request);
    }

    @PatchMapping("/users/{id}/status")
    public UserResponse updateStatus(@PathVariable Long id, @RequestBody UpdateUserStatusRequest request) {
        return identityService.updateStatus(id, request.active());
    }

    @PutMapping("/users/{id}/roles")
    public UserResponse updateRoles(@PathVariable Long id, @Valid @RequestBody UpdateUserRolesRequest request) {
        return identityService.updateRoles(id, request.roleCodes());
    }

    @GetMapping("/roles")
    public List<RoleResponse> listRoles() {
        return identityService.listRoles();
    }
}
