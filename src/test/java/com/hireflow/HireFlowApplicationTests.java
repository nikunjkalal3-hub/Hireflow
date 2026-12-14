package com.hireflow;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import java.util.Map;
import java.util.UUID;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class HireFlowApplicationTests {

    @Autowired
    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    // 1. Application context
    @Test
    void contextLoads() {
    }

    // 2. Successful registration
    @Test
    void shouldRegisterUserSuccessfully() throws Exception {

        String email = "register-" + UUID.randomUUID() + "@gmail.com";

        String requestBody = """
                {
                    "email": "%s",
                    "password": "Password@123"
                }
                """.formatted(email);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message")
                        .value("User registered successfully!"));
    }

    // 3. Duplicate registration
    @Test
    void shouldRejectDuplicateEmailRegistration() throws Exception {

        String email = "duplicate-" + UUID.randomUUID() + "@gmail.com";

        String requestBody = """
                {
                    "email": "%s",
                    "password": "Password@123"
                }
                """.formatted(email);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false));
    }

    // 4. Successful login
    @Test
    void shouldLoginUserSuccessfully() throws Exception {

        String email = "login-" + UUID.randomUUID() + "@gmail.com";

        String registerBody = """
                {
                    "email": "%s",
                    "password": "Password@123"
                }
                """.formatted(email);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated());

        String loginBody = """
                {
                    "email": "%s",
                    "password": "Password@123"
                }
                """.formatted(email);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty());
    }


    @Test
    void shouldRefreshTokensSuccessfully() throws Exception {

        String email = "refresh-" + UUID.randomUUID() + "@gmail.com";

        // Login and capture the original refresh token.
        String oldRefreshToken = getRefreshTokenAfterLogin(email);

        // Send the refresh token as a JSON object.
        MvcResult refreshResult = mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("refreshToken", oldRefreshToken)
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.refreshToken").isNotEmpty())
                .andReturn();

        // Extract the newly issued refresh token.
        String newRefreshToken = com.jayway.jsonpath.JsonPath.read(
                refreshResult.getResponse().getContentAsString(),
                "$.data.refreshToken"
        );

        // The new refresh token should work.
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("refreshToken", newRefreshToken)
                        )))
                .andExpect(status().isOk());

        // The original refresh token must be rejected after rotation.
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("refreshToken", oldRefreshToken)
                        )))
                .andExpect(status().isUnauthorized());
    }

    // 5. Reject request without JWT
    @Test
    void shouldRejectRequestWithoutJwt() throws Exception {

        mockMvc.perform(get("/api/applications"))
                .andExpect(status().isForbidden());
    }

    // 6. Accept valid JWT
    @Test
    void shouldAccessApplicationsWithValidJwt() throws Exception {

        // 1. Register and login using helper
        String email = "jwt-" + UUID.randomUUID() + "@gmail.com";
        String token = registerAndLogin(email, "Password@123");

        // 2. Access protected applications endpoint
        mockMvc.perform(get("/api/applications")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    private String getRefreshTokenAfterLogin(String email) throws Exception {

        String requestBody = """
                {
                    "email": "%s",
                    "password": "Password@123"
                }
                """.formatted(email);

        // Register user
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated());

        // Login user
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andReturn();

        // Extract refresh token
        return com.jayway.jsonpath.JsonPath.read(
                loginResult.getResponse().getContentAsString(),
                "$.data.refreshToken"
        );
    }


    // 7. Reject invalid JWT
    @Test
    void shouldRejectRequestWithInvalidJwt() throws Exception {

        mockMvc.perform(get("/api/applications")
                        .header("Authorization", "Bearer invalid.token.here"))
                .andExpect(status().isForbidden());
    }

    // 8. Create application
    // 8. Create application
    @Test
    void shouldCreateApplicationWithValidJwt() throws Exception {

        String email = "create-" + UUID.randomUUID() + "@gmail.com";
        String token = registerAndLogin(email, "Password@123");

        String applicationBody = """
                {
                    "companyName": "Google",
                    "jobTitle": "Java Backend Developer",
                    "location": "Bangalore",
                    "status": "APPLIED"
                }
                """;

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message")
                        .value("Application created successfully"))
                .andExpect(jsonPath("$.data.companyName").value("Google"))
                .andExpect(jsonPath("$.data.jobTitle")
                        .value("Java Backend Developer"));
    }

    // 9. Retrieve applications
    @Test
    void shouldRetrieveApplicationsWithValidJwt() throws Exception {

        // 1. Register and login user
        String email = "retrieve-" + UUID.randomUUID() + "@gmail.com";
        String token = registerAndLogin(email, "Password@123");

        // 2. Create application
        String applicationBody = """
                {
                    "companyName": "Amazon",
                    "jobTitle": "Java Developer",
                    "location": "Ahmedabad",
                    "status": "APPLIED"
                }
                """;

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationBody))
                .andExpect(status().isCreated());

        // 3. Retrieve applications
        mockMvc.perform(get("/api/applications")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].companyName").value("Amazon"))
                .andExpect(jsonPath("$.data[0].jobTitle").value("Java Developer"));
    }

    // 10. Multi-user data isolation
    @Test
    void shouldKeepApplicationsIsolatedBetweenUsers() throws Exception {

        String emailA = "userA-" + UUID.randomUUID() + "@gmail.com";
        String emailB = "userB-" + UUID.randomUUID() + "@gmail.com";

        String tokenA = registerAndLogin(emailA, "Password@123");
        String tokenB = registerAndLogin(emailB, "Password@123");

        String applicationBody = """
                {
                    "companyName": "Google",
                    "jobTitle": "Backend Developer",
                    "location": "Bangalore",
                    "status": "APPLIED"
                }
                """;

        String response = mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationBody))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long applicationId = objectMapper.readTree(response)
                .path("data")
                .path("id")
                .asLong();

        // User B cannot see User A's applications.
        mockMvc.perform(get("/api/applications")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());

        // User B cannot access User A's application by ID.
        mockMvc.perform(get("/api/applications/{id}", applicationId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
    }

    // 11. Update application
    @Test
    void shouldUpdateApplicationWithValidJwt() throws Exception {

        String email = "update-" + UUID.randomUUID() + "@gmail.com";

        // Register
        String token = registerAndLogin(email, "Password@123");

        // Create application
        String applicationBody = """
                {
                    "companyName": "Google",
                    "jobTitle": "Java Developer",
                    "location": "Bangalore",
                    "status": "APPLIED"
                }
                """;

        MvcResult createResult = mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationBody))
                .andExpect(status().isCreated())
                .andReturn();

        // Extract generated application ID
        String createResponse = createResult.getResponse().getContentAsString();

        Integer applicationId = com.jayway.jsonpath.JsonPath
                .read(createResponse, "$.data.id");

        // Update application
        String updateBody = """
                {
                    "companyName": "Microsoft",
                    "jobTitle": "Spring Boot Developer",
                    "location": "Hyderabad",
                    "status": "INTERVIEW"
                }
                """;

        mockMvc.perform(put("/api/applications/{id}", applicationId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.companyName").value("Microsoft"))
                .andExpect(jsonPath("$.data.jobTitle")
                        .value("Spring Boot Developer"))
                .andExpect(jsonPath("$.data.location").value("Hyderabad"))
                .andExpect(jsonPath("$.data.status").value("INTERVIEW"));
    }


    @Test
    void shouldPreventUserFromUpdatingAnotherUsersApplication() throws Exception {

        // 1. Register and login User A
        String emailA = "userA-" + UUID.randomUUID() + "@test.com";
        String tokenA = registerAndLogin(emailA, "password123");

        // 2. User A creates an application
        String applicationBody = """
                {
                    "companyName": "Google",
                    "jobTitle": "Java Developer",
                    "location": "Bangalore",
                    "status": "APPLIED"
                }
                """;

        MvcResult createResult = mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationBody))
                .andExpect(status().isCreated())
                .andReturn();

        // 3. Extract application ID
        Integer applicationId = com.jayway.jsonpath.JsonPath.read(
                createResult.getResponse().getContentAsString(),
                "$.data.id"
        );

        // 4. Register and login User B
        String emailB = "userB-" + UUID.randomUUID() + "@test.com";
        String tokenB = registerAndLogin(emailB, "password123");

        // 5. User B attempts to update User A's application
        String updateBody = """
                {
                    "companyName": "Microsoft",
                    "jobTitle": "Spring Boot Developer",
                    "location": "Hyderabad",
                    "status": "INTERVIEW"
                }
                """;

        mockMvc.perform(put("/api/applications/{id}", applicationId)
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isNotFound());
    }


    @Test
    void shouldDeleteOwnApplicationSuccessfully() throws Exception {

        // 1. Register User A
        String email = "delete-" + UUID.randomUUID() + "@test.com";

        String token = registerAndLogin(email, "password123");

        // 3. Create an application
        String applicationBody = """
                {
                    "companyName": "Google",
                    "jobTitle": "Java Developer",
                    "location": "Bangalore",
                    "status": "APPLIED"
                }
                """;

        MvcResult createResult = mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationBody))
                .andExpect(status().isCreated())
                .andReturn();

        Integer applicationId = com.jayway.jsonpath.JsonPath.read(
                createResult.getResponse().getContentAsString(),
                "$.data.id"
        );

        // 4. Delete the application
        mockMvc.perform(delete("/api/applications/{id}", applicationId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message")
                        .value("Application deleted successfully"));

        // 5. Verify the application no longer exists
        mockMvc.perform(get("/api/applications/{id}", applicationId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldPreventUserFromDeletingAnotherUsersApplication() throws Exception {

        // 1. Register User A
        String emailA = "deleteA-" + UUID.randomUUID() + "@test.com";

        String tokenA = registerAndLogin(emailA, "password123");

        // 3. User A creates an application
        String applicationBody = """
                {
                    "companyName": "Google",
                    "jobTitle": "Java Developer",
                    "location": "Bangalore",
                    "status": "APPLIED"
                }
                """;

        MvcResult createResult = mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationBody))
                .andExpect(status().isCreated())
                .andReturn();

        Integer applicationId = com.jayway.jsonpath.JsonPath.read(
                createResult.getResponse().getContentAsString(),
                "$.data.id"
        );

        // 4. Register User B
        String emailB = "deleteB-" + UUID.randomUUID() + "@test.com";

        String tokenB = registerAndLogin(emailB, "password123");

        // 6. User B attempts to delete User A's application
        mockMvc.perform(delete("/api/applications/{id}", applicationId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // 7. Verify User A's application still exists
        mockMvc.perform(get("/api/applications/{id}", applicationId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.companyName").value("Google"));
    }

    @Test
    void shouldRejectApplicationWithBlankCompanyName() throws Exception {

        // 1. Register a user
        String email = "validation-" + UUID.randomUUID() + "@test.com";

        String token = registerAndLogin(email, "password123");

        // 3. Create an application with a blank company name
        String invalidBody = """
                {
                    "companyName": "",
                    "jobTitle": "Java Developer",
                    "location": "Ahmedabad",
                    "status": "APPLIED"
                }
                """;

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectApplicationWithBlankJobTitle() throws Exception {

        // 1. Register user
        String email = "validation-" + UUID.randomUUID() + "@test.com";

        String token = registerAndLogin(email, "password123");

        // 3. Send invalid application data
        String invalidBody = """
                {
                    "companyName": "Google",
                    "jobTitle": "",
                    "location": "Ahmedabad",
                    "status": "APPLIED"
                }
                """;

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectApplicationWithBlankLocation() throws Exception {

        // 1. Register user
        String email = "validation-" + UUID.randomUUID() + "@test.com";

        String token = registerAndLogin(email, "password123");

        // 3. Send invalid application data
        String invalidBody = """
                {
                    "companyName": "Google",
                    "jobTitle": "Java Developer",
                    "location": "",
                    "status": "APPLIED"
                }
                """;

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectApplicationWithBlankStatus() throws Exception {

        // 1. Register user
        String email = "validation-" + UUID.randomUUID() + "@test.com";

        String token = registerAndLogin(email, "password123");

        // 3. Send invalid application data
        String invalidBody = """
                {
                    "companyName": "Google",
                    "jobTitle": "Java Developer",
                    "location": "Ahmedabad",
                    "status": ""
                }
                """;

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest());
    }


    @Test
    void shouldRejectJobTitleExceeding100Characters() throws Exception {

        // 1. Register user
        String email = "validation-" + UUID.randomUUID() + "@test.com";

        String token = registerAndLogin(email, "password123");

        // 3. Generate a job title with 101 characters
        String longJobTitle = "A".repeat(101);

        String invalidBody = """
                {
                    "companyName": "Google",
                    "jobTitle": "%s",
                    "location": "Ahmedabad",
                    "status": "APPLIED"
                }
                """.formatted(longJobTitle);

        // 4. Submit invalid application
        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest());
    }


    @Test
    void shouldRejectUpdateWithBlankCompanyName() throws Exception {

        // 1. Register user
        String email = "update-validation-" + UUID.randomUUID() + "@test.com";

        String token = registerAndLogin(email, "password123");

        // 3. Create a valid application
        String applicationBody = """
                {
                    "companyName": "Google",
                    "jobTitle": "Java Developer",
                    "location": "Ahmedabad",
                    "status": "APPLIED"
                }
                """;

        MvcResult createResult = mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationBody))
                .andExpect(status().isCreated())
                .andReturn();

        Integer applicationId = com.jayway.jsonpath.JsonPath.read(
                createResult.getResponse().getContentAsString(),
                "$.data.id"
        );

        // 4. Attempt update with blank company name
        String invalidUpdateBody = """
                {
                    "companyName": "",
                    "jobTitle": "Spring Boot Developer",
                    "location": "Hyderabad",
                    "status": "INTERVIEW"
                }
                """;

        mockMvc.perform(put("/api/applications/{id}", applicationId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidUpdateBody))
                .andExpect(status().isBadRequest());
    }


    @Test
    void shouldReturnNotFoundWhenUpdatingNonExistentApplication() throws Exception {

        // 1. Register user
        String email = "notfound-" + UUID.randomUUID() + "@test.com";

        String token = registerAndLogin(email, "password123");

        // 3. Try updating an application that doesn't exist
        String updateBody = """
                {
                    "companyName": "Microsoft",
                    "jobTitle": "Java Developer",
                    "location": "Ahmedabad",
                    "status": "INTERVIEW"
                }
                """;

        mockMvc.perform(put("/api/applications/{id}", Long.MAX_VALUE)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnNotFoundWhenDeletingNonExistentApplication() throws Exception {

        // 1. Register user
        String email = "delete-notfound-" + UUID.randomUUID() + "@test.com";

        String token = registerAndLogin(email, "password123");

        // 3. Try deleting a nonexistent application
        mockMvc.perform(delete("/api/applications/{id}", Long.MAX_VALUE)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }


    @Test
    void shouldRetrieveApplicationByIdSuccessfully() throws Exception {

        String email = "getbyid-" + UUID.randomUUID() + "@test.com";
        String token = registerAndLogin(email, "password123");

        String applicationBody = """
                {
                    "companyName": "Amazon",
                    "jobTitle": "Backend Developer",
                    "location": "Hyderabad",
                    "status": "APPLIED"
                }
                """;

        MvcResult createResult = mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationBody))
                .andExpect(status().isCreated())
                .andReturn();

        Integer applicationId = com.jayway.jsonpath.JsonPath.read(
                createResult.getResponse().getContentAsString(),
                "$.data.id"
        );

        // Retrieve the application by ID.
        mockMvc.perform(get("/api/applications/{id}", applicationId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.companyName").value("Amazon"))
                .andExpect(jsonPath("$.data.jobTitle").value("Backend Developer"))
                .andExpect(jsonPath("$.data.location").value("Hyderabad"))
                .andExpect(jsonPath("$.data.status").value("APPLIED"));
    }

    @Test
    void shouldReturnNotFoundWhenRetrievingNonExistentApplication() throws Exception {

        // 1. Register user
        String email = "get-notfound-" + UUID.randomUUID() + "@test.com";

        String token = registerAndLogin(email, "password123");

        // 3. Retrieve a nonexistent application
        mockMvc.perform(get("/api/applications/{id}", Long.MAX_VALUE)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }


    @Test
    void shouldFilterApplicationsByStatus() throws Exception {

        // 1. Register user
        String email = "filter-" + UUID.randomUUID() + "@test.com";

        String token = registerAndLogin(email, "password123");

        // 3. Create an APPLIED application
        String appliedBody = """
                {
                    "companyName": "Google",
                    "jobTitle": "Java Developer",
                    "location": "Bangalore",
                    "status": "APPLIED"
                }
                """;

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appliedBody))
                .andExpect(status().isCreated());

        // 4. Create an INTERVIEW application
        String interviewBody = """
                {
                    "companyName": "Microsoft",
                    "jobTitle": "Spring Boot Developer",
                    "location": "Hyderabad",
                    "status": "INTERVIEW"
                }
                """;

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(interviewBody))
                .andExpect(status().isCreated());

        // 5. Filter applications by INTERVIEW
        mockMvc.perform(get("/api/applications/filter")
                        .param("status", "INTERVIEW")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].companyName").value("Microsoft"))
                .andExpect(jsonPath("$.data[0].status").value("INTERVIEW"));
    }

    @Test
    void shouldFilterApplicationsByStatusAndLocation() throws Exception {

        // 1. Register user
        String email = "filter-location-" + UUID.randomUUID() + "@test.com";

        String token = registerAndLogin(email, "password123");

        // 3. Create INTERVIEW application in Hyderabad
        String application1 = """
                {
                    "companyName": "Microsoft",
                    "jobTitle": "Backend Developer",
                    "location": "Hyderabad",
                    "status": "INTERVIEW"
                }
                """;

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(application1))
                .andExpect(status().isCreated());

        // 4. Create INTERVIEW application in Ahmedabad
        String application2 = """
                {
                    "companyName": "Amazon",
                    "jobTitle": "Java Developer",
                    "location": "Ahmedabad",
                    "status": "INTERVIEW"
                }
                """;

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(application2))
                .andExpect(status().isCreated());

        // 5. Create APPLIED application in Hyderabad
        String application3 = """
                {
                    "companyName": "Google",
                    "jobTitle": "Software Engineer",
                    "location": "Hyderabad",
                    "status": "APPLIED"
                }
                """;

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(application3))
                .andExpect(status().isCreated());

        // 6. Filter by INTERVIEW and Hyderabad
        mockMvc.perform(get("/api/applications/filter")
                        .param("status", "INTERVIEW")
                        .param("location", "Hyderabad")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].companyName").value("Microsoft"))
                .andExpect(jsonPath("$.data[0].location").value("Hyderabad"))
                .andExpect(jsonPath("$.data[0].status").value("INTERVIEW"));
    }

    @Test
    void shouldSearchApplicationsByCompanyName() throws Exception {

        // 1. Register user
        String email = "search-company-" + UUID.randomUUID() + "@test.com";

        String token = registerAndLogin(email, "password123");

        // 3. Create Google application
        String application1 = """
                {
                    "companyName": "Google",
                    "jobTitle": "Java Developer",
                    "location": "Bangalore",
                    "status": "APPLIED"
                }
                """;

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(application1))
                .andExpect(status().isCreated());

        // 4. Create Microsoft application
        String application2 = """
                {
                    "companyName": "Microsoft",
                    "jobTitle": "Backend Developer",
                    "location": "Hyderabad",
                    "status": "INTERVIEW"
                }
                """;

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(application2))
                .andExpect(status().isCreated());

        // 5. Search using lowercase partial company name
        mockMvc.perform(get("/api/applications/search/company")
                        .param("name", "goo")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].companyName").value("Google"));
    }

    @Test
    void shouldSearchApplicationsByJobTitle() throws Exception {

        // 1. Register user
        String email = "search-title-" + UUID.randomUUID() + "@test.com";

        String token = registerAndLogin(email, "password123");

        // 3. Create Java Developer application
        String application1 = """
                {
                    "companyName": "Google",
                    "jobTitle": "Java Developer",
                    "location": "Bangalore",
                    "status": "APPLIED"
                }
                """;

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(application1))
                .andExpect(status().isCreated());

        // 4. Create Python Developer application
        String application2 = """
                {
                    "companyName": "Microsoft",
                    "jobTitle": "Python Developer",
                    "location": "Hyderabad",
                    "status": "INTERVIEW"
                }
                """;

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(application2))
                .andExpect(status().isCreated());

        // 5. Search using lowercase partial job title
        mockMvc.perform(get("/api/applications/search/job-title")
                        .param("title", "java")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].jobTitle").value("Java Developer"));
    }

    @Test
    void shouldReturnApplicationsWithPagination() throws Exception {

        String email = "pagination-" + UUID.randomUUID() + "@test.com";

        String token = registerAndLogin(email, "password123");

        String googleBody = """
                {
                    "companyName": "Google",
                    "jobTitle": "Java Developer",
                    "location": "Bangalore",
                    "status": "APPLIED"
                }
                """;

        String amazonBody = """
                {
                    "companyName": "Amazon",
                    "jobTitle": "Backend Developer",
                    "location": "Ahmedabad",
                    "status": "APPLIED"
                }
                """;

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(googleBody))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(amazonBody))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/applications/page")
                        .param("page", "0")
                        .param("size", "1")
                        .param("sortBy", "companyName")
                        .param("direction", "asc")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.totalPages").value(2))
                .andExpect(jsonPath("$.data.content[0].companyName").value("Amazon"));
    }

    @Test
    void shouldReturnPaginatedAndSortedApplications() throws Exception {

        String email = "pagination-" + UUID.randomUUID() + "@test.com";

        String token = registerAndLogin(email, "password123");

        String amazonBody = """
                {
                    "companyName": "Amazon",
                    "jobTitle": "Java Developer",
                    "location": "Bangalore",
                    "status": "APPLIED"
                }
                """;

        String googleBody = """
                {
                    "companyName": "Google",
                    "jobTitle": "Backend Developer",
                    "location": "Ahmedabad",
                    "status": "APPLIED"
                }
                """;

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(googleBody))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(amazonBody))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/applications/page")
                        .param("page", "0")
                        .param("size", "1")
                        .param("sortBy", "companyName")
                        .param("direction", "asc")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.totalPages").value(2))
                .andExpect(jsonPath("$.data.content[0].companyName").value("Amazon"));
    }

    @Test
    void shouldReturnSecondPageOfApplications() throws Exception {

        String email = "page-two-" + UUID.randomUUID() + "@test.com";

        String token = registerAndLogin(email, "password123");

        String amazonBody = """
                {
                    "companyName": "Amazon",
                    "jobTitle": "Java Developer",
                    "location": "Bangalore",
                    "status": "APPLIED"
                }
                """;

        String googleBody = """
                {
                    "companyName": "Google",
                    "jobTitle": "Backend Developer",
                    "location": "Ahmedabad",
                    "status": "APPLIED"
                }
                """;

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(amazonBody))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(googleBody))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/applications/page")
                        .param("page", "1")
                        .param("size", "1")
                        .param("sortBy", "companyName")
                        .param("direction", "asc")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.content[0].companyName").value("Google"));
    }


    @Test
    void shouldRejectUnauthenticatedPaginationRequest() throws Exception {

        mockMvc.perform(get("/api/applications/page")
                        .param("page", "0")
                        .param("size", "5"))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldNotReturnAnotherUsersApplicationsInCompanySearch() throws Exception {

        String emailA = "search-a-" + UUID.randomUUID() + "@test.com";
        String emailB = "search-b-" + UUID.randomUUID() + "@test.com";

        String tokenA = registerAndLogin(emailA, "password123");

        String tokenB = registerAndLogin(emailB, "password123");

        String applicationBody = """
                {
                    "companyName": "Google",
                    "jobTitle": "Java Developer",
                    "location": "Bangalore",
                    "status": "APPLIED"
                }
                """;

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationBody))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/applications/search/company")
                        .param("name", "Google")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    void shouldNotReturnAnotherUsersApplicationsInJobTitleSearch() throws Exception {

        String emailA = "title-a-" + UUID.randomUUID() + "@test.com";
        String emailB = "title-b-" + UUID.randomUUID() + "@test.com";

        String tokenA = registerAndLogin(emailA, "password123");

        String tokenB = registerAndLogin(emailB, "password123");

        String applicationBody = """
                {
                    "companyName": "Google",
                    "jobTitle": "Java Backend Developer",
                    "location": "Bangalore",
                    "status": "APPLIED"
                }
                """;

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationBody))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/applications/search/job-title")
                        .param("title", "Java")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    void shouldNotReturnAnotherUsersApplicationsInPagination() throws Exception {

        String emailA = "page-a-" + UUID.randomUUID() + "@test.com";
        String emailB = "page-b-" + UUID.randomUUID() + "@test.com";

        String tokenA = registerAndLogin(emailA, "password123");

        String tokenB = registerAndLogin(emailB, "password123");

        String applicationBody = """
                {
                    "companyName": "Google",
                    "jobTitle": "Java Developer",
                    "location": "Bangalore",
                    "status": "APPLIED"
                }
                """;

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationBody))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/applications/page")
                        .param("page", "0")
                        .param("size", "5")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(0))
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }

    @Test
    void shouldRejectUnauthenticatedCompanySearch() throws Exception {

        mockMvc.perform(get("/api/applications/search/company")
                        .param("name", "Google"))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectUnauthenticatedJobTitleSearch() throws Exception {

        mockMvc.perform(get("/api/applications/search/job-title")
                        .param("title", "Java"))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturnEmptyContentForOutOfRangePage() throws Exception {

        String email = "out-of-range-" + UUID.randomUUID() + "@test.com";

        String token = registerAndLogin(email, "password123");

        String applicationBody = """
                {
                    "companyName": "Google",
                    "jobTitle": "Java Developer",
                    "location": "Bangalore",
                    "status": "APPLIED"
                }
                """;

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationBody))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/applications/page")
                        .param("page", "10")
                        .param("size", "1")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(0))
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    void shouldRejectCompanySearchWithoutName() throws Exception {

        String email = "missing-name-" + UUID.randomUUID() + "@test.com";

        String token = registerAndLogin(email, "password123");

        mockMvc.perform(get("/api/applications/search/company")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectJobTitleSearchWithoutTitle() throws Exception {

        String email = "missing-title-" + UUID.randomUUID() + "@test.com";

        String token = registerAndLogin(email, "password123");

        mockMvc.perform(get("/api/applications/search/job-title")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest());
    }


    private String registerAndLogin(String email, String password) throws Exception {

        String requestBody = """
                {
                    "email": "%s",
                    "password": "%s"
                }
                """.formatted(email, password);

        // Register user
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated());

        // Login user
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andReturn();

        // Extract JWT
        return com.jayway.jsonpath.JsonPath.read(
                loginResult.getResponse().getContentAsString(),
                "$.data.accessToken"
        );
    }

    @Test
    void getApplicationsSuccessfully() throws Exception {

        String email = "test-" + UUID.randomUUID() + "@test.com";
        String token = registerAndLogin(email, "password123");

        String applicationBody = """
                {
                    "companyName": "Microsoft",
                    "jobTitle": "Spring Boot Developer",
                    "location": "Ahmedabad",
                    "status": "APPLIED"
                }
                """;

        // Create an application.
        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationBody))
                .andExpect(status().isCreated());

        // Retrieve applications.
        mockMvc.perform(get("/api/applications")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].companyName").value("Microsoft"));
    }

    @Test
    void shouldLogoutSuccessfully() throws Exception {

        String email = "logout-" + UUID.randomUUID() + "@gmail.com";

        String refreshToken = getRefreshTokenAfterLogin(email);

        mockMvc.perform(post("/api/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("refreshToken", refreshToken)
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("refreshToken", refreshToken)
                        )))
                .andExpect(status().isUnauthorized());
    }

}
