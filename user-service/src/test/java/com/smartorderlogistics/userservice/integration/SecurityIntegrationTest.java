package com.smartorderlogistics.userservice.integration;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSObject;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.smartorderlogistics.userservice.entity.Role;
import com.smartorderlogistics.userservice.entity.RoleName;
import com.smartorderlogistics.userservice.entity.User;
import com.smartorderlogistics.userservice.entity.UserStatus;
import com.smartorderlogistics.userservice.repository.RoleRepository;
import com.smartorderlogistics.userservice.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityIntegrationTest {

    private static final String JWT_SECRET =
            "test-secret-for-user-service-security-tests-2026";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Role userRole;
    private Role adminRole;

    @BeforeEach
    void setUp() {

        userRepository.deleteAll();

        userRole = roleRepository
                .findByName(RoleName.USER)
                .orElseThrow();

        adminRole = roleRepository
                .findByName(RoleName.ADMIN)
                .orElseThrow();
    }

    // =========================================================
    // AUTHENTICATION TESTS
    // =========================================================

    @Test
    void requestWithoutToken_shouldReturn401Json()
            throws Exception {

        mockMvc.perform(
                get("/api/users/999")
        )
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(
                        APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.status")
                        .value(401))
                .andExpect(jsonPath("$.error")
                        .value("Unauthorized"))
                .andExpect(jsonPath("$.message")
                        .value(
                                "Authentication is required or the provided token is invalid"
                        ));
    }

    @Test
    void malformedToken_shouldReturn401Json()
            throws Exception {

        mockMvc.perform(
                get("/api/users/999")
                        .header(
                                "Authorization",
                                "Bearer this-is-not-a-valid-jwt"
                        )
        )
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(
                        APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.status")
                        .value(401))
                .andExpect(jsonPath("$.error")
                        .value("Unauthorized"));
    }

    @Test
    void tokenWithInvalidSignature_shouldReturn401()
            throws Exception {

        User user = createUser(
                "Invalid",
                "Signature",
                "invalid-signature@test.com",
                UserStatus.ACTIVE,
                userRole
        );

        String token = createToken(
                user.getId(),
                List.of("USER"),
                Instant.now().plusSeconds(3600),
                "different-secret-than-configured-2026"
        );

        mockMvc.perform(
                get("/api/users/" + user.getId())
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
        )
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(
                        APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.status")
                        .value(401))
                .andExpect(jsonPath("$.error")
                        .value("Unauthorized"));
    }

    @Test
    void expiredToken_shouldReturn401()
            throws Exception {

        User user = createUser(
                "Expired",
                "Token",
                "expired-token@test.com",
                UserStatus.ACTIVE,
                userRole
        );

        String token = createToken(
                user.getId(),
                List.of("USER"),
                Instant.now().minusSeconds(60),
                JWT_SECRET
        );

        mockMvc.perform(
                get("/api/users/" + user.getId())
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
        )
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(
                        APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.status")
                        .value(401))
                .andExpect(jsonPath("$.error")
                        .value("Unauthorized"));
    }

    // =========================================================
    // OWNERSHIP / READ AUTHORIZATION
    // =========================================================

    @Test
    void userAccessingOwnProfile_shouldReturn200()
            throws Exception {

        User user = createUser(
                "Normal",
                "User",
                "normal-user@test.com",
                UserStatus.ACTIVE,
                userRole
        );

        String token = createToken(
                user.getId(),
                List.of("USER"),
                Instant.now().plusSeconds(3600),
                JWT_SECRET
        );

        mockMvc.perform(
                get("/api/users/" + user.getId())
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(user.getId()))
                .andExpect(jsonPath("$.email")
                        .value("normal-user@test.com"))
                .andExpect(jsonPath("$.status")
                        .value("ACTIVE"));
    }

    @Test
    void userAccessingAnotherUser_shouldReturn403()
            throws Exception {

        User firstUser = createUser(
                "First",
                "User",
                "first-user@test.com",
                UserStatus.ACTIVE,
                userRole
        );

        User secondUser = createUser(
                "Second",
                "User",
                "second-user@test.com",
                UserStatus.ACTIVE,
                userRole
        );

        String token = createToken(
                firstUser.getId(),
                List.of("USER"),
                Instant.now().plusSeconds(3600),
                JWT_SECRET
        );

        mockMvc.perform(
                get("/api/users/" + secondUser.getId())
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
        )
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(
                        APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.status")
                        .value(403))
                .andExpect(jsonPath("$.error")
                        .value("Forbidden"))
                .andExpect(jsonPath("$.message")
                        .value(
                                "You do not have permission to access this resource"
                        ));
    }

    @Test
    void normalUserAccessingAdminEndpoint_shouldReturn403()
            throws Exception {

        User user = createUser(
                "Normal",
                "User",
                "normal-admin-test@test.com",
                UserStatus.ACTIVE,
                userRole
        );

        String token = createToken(
                user.getId(),
                List.of("USER"),
                Instant.now().plusSeconds(3600),
                JWT_SECRET
        );

        mockMvc.perform(
                get("/api/users/email/anyone@test.com")
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
        )
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(
                        APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.status")
                        .value(403))
                .andExpect(jsonPath("$.error")
                        .value("Forbidden"));
    }

    @Test
    void adminAccessingAdminEndpoint_shouldReturn200()
            throws Exception {

        User admin = createUser(
                "System",
                "Admin",
                "admin@test.com",
                UserStatus.ACTIVE,
                adminRole
        );

        String token = createToken(
                admin.getId(),
                List.of("ADMIN"),
                Instant.now().plusSeconds(3600),
                JWT_SECRET
        );

        mockMvc.perform(
                get("/api/users/email/admin@test.com")
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email")
                        .value("admin@test.com"))
                .andExpect(jsonPath("$.status")
                        .value("ACTIVE"));
    }

    // =========================================================
    // ACCOUNT STATUS SECURITY
    // =========================================================

    @Test
    void lockedUserWithValidToken_shouldReturn401()
            throws Exception {

        User user = createUser(
                "Locked",
                "User",
                "locked-user@test.com",
                UserStatus.LOCKED,
                userRole
        );

        String token = createToken(
                user.getId(),
                List.of("USER"),
                Instant.now().plusSeconds(3600),
                JWT_SECRET
        );

        mockMvc.perform(
                get("/api/users/" + user.getId())
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
        )
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(
                        APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.status")
                        .value(401))
                .andExpect(jsonPath("$.error")
                        .value("Unauthorized"));
    }

    @Test
    void inactiveUserWithValidToken_shouldReturn401()
            throws Exception {

        User user = createUser(
                "Inactive",
                "User",
                "inactive-user@test.com",
                UserStatus.INACTIVE,
                userRole
        );

        String token = createToken(
                user.getId(),
                List.of("USER"),
                Instant.now().plusSeconds(3600),
                JWT_SECRET
        );

        mockMvc.perform(
                get("/api/users/" + user.getId())
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
        )
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(
                        APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.status")
                        .value(401))
                .andExpect(jsonPath("$.error")
                        .value("Unauthorized"));
    }

    @Test
    void deletedUserWithValidToken_shouldReturn401()
            throws Exception {

        User user = createUser(
                "Deleted",
                "User",
                "deleted-user@test.com",
                UserStatus.ACTIVE,
                userRole
        );

        Long userId = user.getId();

        String token = createToken(
                userId,
                List.of("USER"),
                Instant.now().plusSeconds(3600),
                JWT_SECRET
        );

        userRepository.deleteById(userId);
        userRepository.flush();

        mockMvc.perform(
                get("/api/users/" + userId)
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
        )
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(
                        APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.status")
                        .value(401))
                .andExpect(jsonPath("$.error")
                        .value("Unauthorized"));
    }

    // =========================================================
    // PROFILE UPDATE AUTHORIZATION
    // =========================================================

    @Test
    void userUpdatingOwnProfile_shouldReturn200()
            throws Exception {

        User user = createUser(
                "Normal",
                "User",
                "update-own@test.com",
                UserStatus.ACTIVE,
                userRole
        );

        String token = createToken(
                user.getId(),
                List.of("USER"),
                Instant.now().plusSeconds(3600),
                JWT_SECRET
        );

        String requestBody = """
                {
                    "firstName": "Updated",
                    "lastName": "User"
                }
                """;

        mockMvc.perform(
                patch("/api/users/" + user.getId())
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
                        .contentType(APPLICATION_JSON)
                        .content(requestBody)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName")
                        .value("Updated"))
                .andExpect(jsonPath("$.lastName")
                        .value("User"));
    }

    @Test
    void userUpdatingAnotherUser_shouldReturn403()
            throws Exception {

        User firstUser = createUser(
                "First",
                "User",
                "first-update@test.com",
                UserStatus.ACTIVE,
                userRole
        );

        User secondUser = createUser(
                "Second",
                "User",
                "second-update@test.com",
                UserStatus.ACTIVE,
                userRole
        );

        String token = createToken(
                firstUser.getId(),
                List.of("USER"),
                Instant.now().plusSeconds(3600),
                JWT_SECRET
        );

        String requestBody = """
                {
                    "firstName": "Hacked",
                    "lastName": "User"
                }
                """;

        mockMvc.perform(
                patch("/api/users/" + secondUser.getId())
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
                        .contentType(APPLICATION_JSON)
                        .content(requestBody)
        )
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status")
                        .value(403))
                .andExpect(jsonPath("$.error")
                        .value("Forbidden"));
    }

    // =========================================================
    // PASSWORD AUTHORIZATION
    // =========================================================

    @Test
    void userChangingOwnPassword_shouldReturn204()
            throws Exception {

        User user = createUser(
                "Password",
                "User",
                "change-password@test.com",
                UserStatus.ACTIVE,
                userRole
        );

        user.changePassword(
                passwordEncoder.encode("OldPassword123!")
        );

        userRepository.saveAndFlush(user);

        String token = createToken(
                user.getId(),
                List.of("USER"),
                Instant.now().plusSeconds(3600),
                JWT_SECRET
        );

        String requestBody = """
                {
                    "currentPassword": "OldPassword123!",
                    "newPassword": "NewPassword123!"
                }
                """;

        mockMvc.perform(
                patch(
                        "/api/users/"
                                + user.getId()
                                + "/password"
                )
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
                        .contentType(APPLICATION_JSON)
                        .content(requestBody)
        )
                .andExpect(status().isNoContent());
    }

    @Test
    void userChangingAnotherUsersPassword_shouldReturn403()
            throws Exception {

        User firstUser = createUser(
                "First",
                "User",
                "first-password@test.com",
                UserStatus.ACTIVE,
                userRole
        );

        User secondUser = createUser(
                "Second",
                "User",
                "second-password@test.com",
                UserStatus.ACTIVE,
                userRole
        );

        String token = createToken(
                firstUser.getId(),
                List.of("USER"),
                Instant.now().plusSeconds(3600),
                JWT_SECRET
        );

        String requestBody = """
                {
                    "currentPassword": "OldPassword123!",
                    "newPassword": "HackedPassword123!"
                }
                """;

        mockMvc.perform(
                patch(
                        "/api/users/"
                                + secondUser.getId()
                                + "/password"
                )
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
                        .contentType(APPLICATION_JSON)
                        .content(requestBody)
        )
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status")
                        .value(403))
                .andExpect(jsonPath("$.error")
                        .value("Forbidden"));
    }

    // =========================================================
    // STATUS AUTHORIZATION
    // =========================================================

    @Test
    void userChangingStatus_shouldReturn403()
            throws Exception {

        User user = createUser(
                "Normal",
                "User",
                "status-user@test.com",
                UserStatus.ACTIVE,
                userRole
        );

        String token = createToken(
                user.getId(),
                List.of("USER"),
                Instant.now().plusSeconds(3600),
                JWT_SECRET
        );

        String requestBody = """
                {
                    "status": "LOCKED"
                }
                """;

        mockMvc.perform(
                patch(
                        "/api/users/"
                                + user.getId()
                                + "/status"
                )
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
                        .contentType(APPLICATION_JSON)
                        .content(requestBody)
        )
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status")
                        .value(403))
                .andExpect(jsonPath("$.error")
                        .value("Forbidden"));
    }

    @Test
    void adminChangingUserStatus_shouldReturn200()
            throws Exception {

        User admin = createUser(
                "System",
                "Admin",
                "status-admin@test.com",
                UserStatus.ACTIVE,
                adminRole
        );

        User target = createUser(
                "Target",
                "User",
                "status-target@test.com",
                UserStatus.ACTIVE,
                userRole
        );

        String token = createToken(
                admin.getId(),
                List.of("ADMIN"),
                Instant.now().plusSeconds(3600),
                JWT_SECRET
        );

        String requestBody = """
                {
                    "status": "INACTIVE"
                }
                """;

        mockMvc.perform(
                patch(
                        "/api/users/"
                                + target.getId()
                                + "/status"
                )
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
                        .contentType(APPLICATION_JSON)
                        .content(requestBody)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("INACTIVE"));
    }

    // =========================================================
    // ROLE AUTHORIZATION
    // =========================================================

    @Test
    void userAssigningAdminRole_shouldReturn403()
            throws Exception {

        User user = createUser(
                "Normal",
                "User",
                "assign-role-user@test.com",
                UserStatus.ACTIVE,
                userRole
        );

        String token = createToken(
                user.getId(),
                List.of("USER"),
                Instant.now().plusSeconds(3600),
                JWT_SECRET
        );

        String requestBody = """
                {
                    "role": "ADMIN"
                }
                """;

        mockMvc.perform(
                post(
                        "/api/users/"
                                + user.getId()
                                + "/roles"
                )
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
                        .contentType(APPLICATION_JSON)
                        .content(requestBody)
        )
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status")
                        .value(403))
                .andExpect(jsonPath("$.error")
                        .value("Forbidden"));
    }

    @Test
    void adminAssigningRole_shouldReturn200()
            throws Exception {

        User admin = createUser(
                "System",
                "Admin",
                "role-admin@test.com",
                UserStatus.ACTIVE,
                adminRole
        );

        User target = createUser(
                "Target",
                "User",
                "role-target@test.com",
                UserStatus.ACTIVE,
                userRole
        );

        String token = createToken(
                admin.getId(),
                List.of("ADMIN"),
                Instant.now().plusSeconds(3600),
                JWT_SECRET
        );

        String requestBody = """
                {
                    "role": "ADMIN"
                }
                """;

        mockMvc.perform(
                post(
                        "/api/users/"
                                + target.getId()
                                + "/roles"
                )
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
                        .contentType(APPLICATION_JSON)
                        .content(requestBody)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles")
                        .isArray());
    }

    @Test
    void userRemovingRole_shouldReturn403()
            throws Exception {

        User user = createUser(
                "Normal",
                "User",
                "remove-role-user@test.com",
                UserStatus.ACTIVE,
                userRole
        );

        String token = createToken(
                user.getId(),
                List.of("USER"),
                Instant.now().plusSeconds(3600),
                JWT_SECRET
        );

        mockMvc.perform(
                delete(
                        "/api/users/"
                                + user.getId()
                                + "/roles/ADMIN"
                )
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
        )
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status")
                        .value(403))
                .andExpect(jsonPath("$.error")
                        .value("Forbidden"));
    }

    // =========================================================
    // TEST DATA HELPERS
    // =========================================================

    private User createUser(
            String firstName,
            String lastName,
            String email,
            UserStatus status,
            Role role
    ) {

        User user = new User(
                firstName,
                lastName,
                email,
                "test-password-hash",
                status
        );

        user.addRole(role);

        return userRepository.saveAndFlush(user);
    }

    private String createToken(
            Long userId,
            List<String> roles,
            Instant expiration,
            String secret
    ) throws Exception {

        JWTClaimsSet claims =
                new JWTClaimsSet.Builder()
                        .subject(String.valueOf(userId))
                        .claim("userId", userId)
                        .claim("roles", roles)
                        .issueTime(new Date())
                        .expirationTime(
                                Date.from(expiration)
                        )
                        .build();

        JWSObject jwsObject = new JWSObject(
                new JWSHeader(JWSAlgorithm.HS256),
                new com.nimbusds.jose.Payload(
                        claims.toJSONObject()
                )
        );

        jwsObject.sign(
                new MACSigner(
                        secret.getBytes(StandardCharsets.UTF_8)
                )
        );

        return jwsObject.serialize();
    }
}