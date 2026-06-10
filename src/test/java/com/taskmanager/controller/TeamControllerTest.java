package com.taskmanager.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskmanager.dto.request.AuthRequest;
import com.taskmanager.dto.request.TeamRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TeamControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String ownerToken;
    private String memberToken;

    @BeforeEach
    void setUp() throws Exception {
        ownerToken = registerAndGetToken("owner", "owner@example.com");
        memberToken = registerAndGetToken("member", "member@example.com");
    }

    private String registerAndGetToken(String username, String email) throws Exception {
        AuthRequest.Register reg = new AuthRequest.Register();
        reg.setUsername(username);
        reg.setEmail(email);
        reg.setPassword("Password123!");

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reg)))
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();
    }

    @Test
    void createTeam_ShouldSucceed() throws Exception {
        TeamRequest.Create req = new TeamRequest.Create();
        req.setName("Engineering Team");
        req.setDescription("Backend engineers");

        mockMvc.perform(post("/api/teams")
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("Engineering Team"))
                .andExpect(jsonPath("$.data.inviteCode").exists())
                .andExpect(jsonPath("$.data.members").isArray());
    }

    @Test
    void joinTeam_ShouldSucceed_WithValidInviteCode() throws Exception {
        // Owner creates team
        TeamRequest.Create createReq = new TeamRequest.Create();
        createReq.setName("Test Team");

        MvcResult createResult = mockMvc.perform(post("/api/teams")
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createReq)))
                .andReturn();

        String inviteCode = objectMapper.readTree(
                createResult.getResponse().getContentAsString())
                .path("data").path("inviteCode").asText();

        // Member joins with invite code
        TeamRequest.Join joinReq = new TeamRequest.Join();
        joinReq.setInviteCode(inviteCode);

        mockMvc.perform(post("/api/teams/join")
                .header("Authorization", "Bearer " + memberToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(joinReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.members.length()").value(2));
    }

    @Test
    void joinTeam_ShouldFail_WithInvalidCode() throws Exception {
        TeamRequest.Join joinReq = new TeamRequest.Join();
        joinReq.setInviteCode("INVALIDCODE");

        mockMvc.perform(post("/api/teams/join")
                .header("Authorization", "Bearer " + memberToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(joinReq)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getMyTeams_ShouldReturnTeams() throws Exception {
        TeamRequest.Create req = new TeamRequest.Create();
        req.setName("My Team");

        mockMvc.perform(post("/api/teams")
                .header("Authorization", "Bearer " + ownerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)));

        mockMvc.perform(get("/api/teams/my")
                .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray());
    }
}
