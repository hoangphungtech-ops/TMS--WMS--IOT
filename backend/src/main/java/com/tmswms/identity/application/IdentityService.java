package com.tmswms.identity.application;

import com.tmswms.common.api.PageResponse;
import com.tmswms.common.event.AuditEvent;
import com.tmswms.common.exception.ApiException;
import com.tmswms.config.JwtService;
import com.tmswms.identity.api.IdentityDtos.*;
import com.tmswms.identity.domain.Role;
import com.tmswms.identity.domain.User;
import com.tmswms.identity.infrastructure.RoleRepository;
import com.tmswms.identity.infrastructure.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class IdentityService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final ApplicationEventPublisher events;

    public IdentityService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            ApplicationEventPublisher events
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.events = events;
    }

    @Transactional
    public LoginResponse login(LoginRequest req) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.username().trim(), req.password())
        );
        User user = userRepository.findByUsername(req.username().trim())
                .orElseThrow(() -> ApiException.unauthorized("Invalid credentials"));
        if (!user.isActive()) {
            throw ApiException.forbidden("User account is disabled");
        }
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        Set<String> roleCodes = user.getRoles().stream().map(Role::getCode).collect(Collectors.toSet());
        String token = jwtService.generateToken(user.getUsername(), user.getId(), roleCodes);
        events.publishEvent(new AuditEvent(null, user.getId(), user.getUsername(), "identity",
                "LOGIN", "User", String.valueOf(user.getId()), null, "{\"username\":\"" + user.getUsername() + "\"}",
                null, Instant.now()));
        return new LoginResponse(token, jwtService.getExpirationSeconds(), UserResponse.from(user));
    }

    @Transactional(readOnly = true)
    public UserResponse me(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        return UserResponse.from(user);
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> listUsers(Pageable pageable) {
        return PageResponse.from(userRepository.findAll(pageable).map(UserResponse::from));
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> listRoles() {
        return roleRepository.findAll().stream().map(RoleResponse::from).toList();
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest req) {
        String username = req.username().trim();
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByUsername(username)) {
            throw ApiException.conflict("Username already exists: " + username);
        }
        if (userRepository.existsByEmail(email)) {
            throw ApiException.conflict("Email already exists: " + email);
        }
        Set<Role> roles = resolveRoles(req.roleCodes());
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setFullName(req.fullName().trim());
        user.setPhone(req.phone());
        user.setActive(true);
        user.setRoles(roles);
        User saved = userRepository.save(user);
        events.publishEvent(AuditEvent.of("identity", "CREATE_USER", "User",
                String.valueOf(saved.getId()), "{\"username\":\"" + saved.getUsername() + "\"}"));
        return UserResponse.from(saved);
    }

    @Transactional
    public UserResponse updateStatus(Long id, boolean active) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("User not found: " + id));
        user.setActive(active);
        User saved = userRepository.save(user);
        events.publishEvent(AuditEvent.of("identity", "UPDATE_USER_STATUS", "User",
                String.valueOf(id), "{\"active\":" + active + "}"));
        return UserResponse.from(saved);
    }

    @Transactional
    public UserResponse updateRoles(Long id, Set<String> roleCodes) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("User not found: " + id));
        user.setRoles(resolveRoles(roleCodes));
        User saved = userRepository.save(user);
        events.publishEvent(AuditEvent.of("identity", "UPDATE_USER_ROLES", "User",
                String.valueOf(id), "{\"roles\":\"" + String.join(",", roleCodes) + "\"}"));
        return UserResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public User findUserEntity(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("User not found: " + id));
    }

    @Transactional(readOnly = true)
    public User findUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> ApiException.notFound("User not found: " + username));
    }

    private Set<Role> resolveRoles(Set<String> codes) {
        Set<String> normalized = codes.stream().map(c -> c.trim().toUpperCase()).collect(Collectors.toSet());
        Set<Role> found = roleRepository.findByCodeIn(normalized);
        if (found.size() != normalized.size()) {
            throw ApiException.badRequest("One or more role codes are invalid");
        }
        return found;
    }
}
