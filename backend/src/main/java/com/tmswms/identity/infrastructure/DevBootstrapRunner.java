package com.tmswms.identity.infrastructure;

import com.tmswms.identity.domain.Role;
import com.tmswms.identity.domain.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Component
@Profile("dev")
public class DevBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DevBootstrapRunner.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final boolean seedDemoUsers;
    private final String defaultAdminPassword;
    private final String defaultDemoPassword;

    public DevBootstrapRunner(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.bootstrap.seed-demo-users:false}") boolean seedDemoUsers,
            @Value("${app.bootstrap.default-admin-password:}") String defaultAdminPassword,
            @Value("${app.bootstrap.default-demo-password:}") String defaultDemoPassword
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.seedDemoUsers = seedDemoUsers;
        this.defaultAdminPassword = defaultAdminPassword;
        this.defaultDemoPassword = defaultDemoPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!seedDemoUsers) {
            return;
        }
        if (defaultAdminPassword.isBlank() || defaultDemoPassword.isBlank()) {
            log.warn("Dev bootstrap skipped: default passwords are blank");
            return;
        }
        ensureUser("admin", "admin@tmswms.local", "System Admin", defaultAdminPassword, Set.of("ADMIN"));
        ensureUser("wh_manager", "wh.manager@tmswms.local", "Warehouse Manager", defaultDemoPassword, Set.of("WAREHOUSE_MANAGER"));
        ensureUser("wh_staff", "wh.staff@tmswms.local", "Warehouse Staff", defaultDemoPassword, Set.of("WAREHOUSE_STAFF"));
        ensureUser("dispatcher", "dispatcher@tmswms.local", "Transport Dispatcher", defaultDemoPassword, Set.of("DISPATCHER"));
        ensureUser("driver1", "driver1@tmswms.local", "Nguyen Van Tai", defaultDemoPassword, Set.of("DRIVER"));
        ensureUser("iot_viewer", "iot.viewer@tmswms.local", "IoT Operator", defaultDemoPassword, Set.of("IOT_VIEWER"));
    }

    private void ensureUser(String username, String email, String fullName, String rawPassword, Set<String> roleCodes) {
        if (userRepository.existsByUsername(username)) {
            return;
        }
        Set<Role> roles = roleRepository.findByCodeIn(roleCodes);
        if (roles.isEmpty()) {
            log.warn("Skipping dev user {} — roles {} not found", username, roleCodes);
            return;
        }
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setFullName(fullName);
        u.setPasswordHash(passwordEncoder.encode(rawPassword));
        u.setActive(true);
        u.setRoles(roles);
        userRepository.save(u);
        log.info("Bootstrapped dev user '{}' with roles {}", username, roleCodes);
    }
}
