package com.taskmanager.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskmanager.dto.request.AuthRequest;
import com.taskmanager.dto.request.TaskRequest;
import com.taskmanager.entity.Task;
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

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String accessToken;

    @BeforeEach
    void setUp() throws Exception {
        AuthRequest.Register reg = new AuthRequest.Register();
        reg.setUsername("taskuser");
        reg.setEmail("taskuser@example.com");
        reg.setPassword("Password123!");

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reg)))
                .andReturn();

        String json = result.getResponse().getContentAsString();
        accessToken = objectMapper.readTree(json).path("data").path("accessToken").asText();
    }

    @Test
    void createTask_ShouldSucceed_WhenAuthenticated() throws Exception {
        TaskRequest.Create req = new TaskRequest.Create();
        req.setTitle("Implement login feature");
        req.setDescription("Build JWT-based login");
        req.setDueDate(LocalDate.now().plusDays(7));
        req.setPriority(Task.Priority.HIGH);

        mockMvc.perform(post("/api/tasks")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.title").value("Implement login feature"))
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andExpect(jsonPath("$.data.priority").value("HIGH"));
    }

    @Test
    void createTask_ShouldFail_WhenUnauthenticated() throws Exception {
        TaskRequest.Create req = new TaskRequest.Create();
        req.setTitle("Test task");

        mockMvc.perform(post("/api/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    @Test
    void getTask_ShouldReturn404_WhenNotFound() throws Exception {
        mockMvc.perform(get("/api/tasks/99999")
                .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateTask_ShouldMarkCompleted() throws Exception {
        // Create
        TaskRequest.Create createReq = new TaskRequest.Create();
        createReq.setTitle("Task to complete");

        MvcResult createResult = mockMvc.perform(post("/api/tasks")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createReq)))
                .andReturn();

        Long taskId = objectMapper.readTree(
                createResult.getResponse().getContentAsString()).path("data").path("id").asLong();

        // Complete
        mockMvc.perform(patch("/api/tasks/" + taskId + "/complete")
                .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));
    }

    @Test
    void getMyTasks_ShouldReturnPaginatedResults() throws Exception {
        // Create a couple tasks
        for (int i = 1; i <= 3; i++) {
            TaskRequest.Create req = new TaskRequest.Create();
            req.setTitle("My task " + i);
            mockMvc.perform(post("/api/tasks")
                    .header("Authorization", "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(req)));
        }

        mockMvc.perform(get("/api/tasks/my")
                .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray());
    }

    @Test
    void searchTasks_ShouldReturnMatchingTasks() throws Exception {
        TaskRequest.Create req = new TaskRequest.Create();
        req.setTitle("Unique searchable title XYZ");
        mockMvc.perform(post("/api/tasks")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)));

        mockMvc.perform(get("/api/tasks/search?keyword=searchable")
                .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray());
    }
}
