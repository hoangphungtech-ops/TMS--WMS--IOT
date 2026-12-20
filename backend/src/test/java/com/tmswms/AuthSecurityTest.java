package com.tmswms;

import tools.jackson.databind.ObjectMapper;
import com.tmswms.identity.domain.Role;
import com.tmswms.identity.domain.User;
import com.tmswms.identity.infrastructure.RoleRepository;
import com.tmswms.identity.infrastructure.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.Set;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthSecurityTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired RoleRepository roleRepository;
    @Autowired UserRepository userRepository;
    @Autowired PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        roleRepository.deleteAll();
        Role adminRole = roleRepository.save(new Role("ADMIN", "Admin", "System Admin"));
        Role viewerRole = roleRepository.save(new Role("IOT_VIEWER", "Viewer", "IoT Viewer"));

        User admin = new User();
        admin.setUsername("testadmin");
        admin.setEmail("testadmin@tmswms.local");
        admin.setFullName("Test Admin");
        admin.setPasswordHash(passwordEncoder.encode("StrongPass!123"));
        admin.setActive(true);
        admin.setRoles(Set.of(adminRole));
        userRepository.save(admin);

        User viewer = new User();
        viewer.setUsername("testviewer");
        viewer.setEmail("testviewer@tmswms.local");
        viewer.setFullName("Test Viewer");
        viewer.setPasswordHash(passwordEncoder.encode("StrongPass!123"));
        viewer.setActive(true);
        viewer.setRoles(Set.of(viewerRole));
        userRepository.save(viewer);
    }

    @Test
    void healthEndpointIsPublic() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void protectedEndpointRejectsUnauthenticated() throws Exception {
        mockMvc.perform(get("/api/v1/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists("X-Correlation-Id"));
    }

    @Test
    void loginIssuesJwtAndEnforcesRbac() throws Exception {
        String adminLoginBody = objectMapper.writeValueAsString(Map.of(
                "username", "testadmin",
                "password", "StrongPass!123"
        ));
        String adminResponse = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(adminLoginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.roles[0]").value("ADMIN"))
                .andReturn().getResponse().getContentAsString();
        String adminToken = objectMapper.readTree(adminResponse).get("accessToken").asText();

        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        String viewerLoginBody = objectMapper.writeValueAsString(Map.of(
                "username", "testviewer",
                "password", "StrongPass!123"
        ));
        String viewerResponse = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(viewerLoginBody))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String viewerToken = objectMapper.readTree(viewerResponse).get("accessToken").asText();

        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + viewerToken))
                .andExpect(status().isForbidden());
    }
}
