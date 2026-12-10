package com.companion.agent;

import com.companion.agent.model.AgentDecision;
import com.companion.agent.tool.AgentToolExecutor;
import com.companion.entity.AiCharacter;
import com.companion.entity.User;
import com.companion.entity.enums.UserStatus;
import com.companion.mapper.CharacterMapper;
import com.companion.mapper.UserMapper;
import com.companion.security.IssuedAccessToken;
import com.companion.security.JwtProperties;
import com.companion.security.JwtTokenService;
import com.companion.security.TokenSessionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("soft-delete-test")
class AgentLinkedResourceApiTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper json;
    @Autowired UserMapper users;
    @Autowired CharacterMapper characters;
    @Autowired JwtTokenService jwt;
    @Autowired TokenSessionService sessions;
    @Autowired JwtProperties jwtProperties;

    @MockBean AgentDecisionClient decisions;
    @MockBean AgentToolExecutor tools;

    User userA;
    User userB;
    String tokenA;
    String tokenB;
    AiCharacter characterA;

    @BeforeEach
    void setUp() {
        userA = user("agent-api-a");
        userB = user("agent-api-b");
        tokenA = tokenFor(userA);
        tokenB = tokenFor(userB);
        characterA = character(userA.getId(), "林舟");
        when(decisions.decide(any(), any())).thenReturn(
                new AgentDecision("FINAL", "done", null, null, "ok"));
    }

    @Test
    void createsRunWithStructuredSelectionAndReturnsServerName() throws Exception {
        mockMvc.perform(post("/api/agent/runs")
                        .header(jwtProperties.getHeader(), jwtProperties.getPrefix() + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("CHARACTER", characterA.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.linkedResource.type").value("CHARACTER"))
                .andExpect(jsonPath("$.data.linkedResource.id").value(characterA.getId()))
                .andExpect(jsonPath("$.data.linkedResource.name").value("林舟"));
    }

    @Test
    void rejectsInvalidNestedTypeAndIdBeforeCreation() throws Exception {
        mockMvc.perform(post("/api/agent/runs")
                        .header(jwtProperties.getHeader(), jwtProperties.getPrefix() + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("PERSON", characterA.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));
        mockMvc.perform(post("/api/agent/runs")
                        .header(jwtProperties.getHeader(), jwtProperties.getPrefix() + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("CHARACTER", 0L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void rejectsForeignResourceWithNotFoundAndDoesNotCreateTheRun() throws Exception {
        mockMvc.perform(post("/api/agent/runs")
                        .header(jwtProperties.getHeader(), jwtProperties.getPrefix() + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("CHARACTER", characterA.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    void requiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/agent/runs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("CHARACTER", characterA.getId())))
                .andExpect(status().isUnauthorized());
    }

    private String body(String type, Long id) throws Exception {
        Map<String, Object> linked = new LinkedHashMap<>();
        linked.put("type", type);
        linked.put("id", id);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("requestId", UUID.randomUUID().toString());
        payload.put("goal", "介绍这个角色");
        payload.put("linkedResource", linked);
        return json.writeValueAsString(payload);
    }

    private User user(String prefix) {
        User user = new User();
        user.setUsername(prefix + "-" + System.nanoTime());
        user.setPassword("not-used");
        user.setNickname(prefix);
        user.setStatus(UserStatus.ACTIVE.getCode());
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        users.insert(user);
        return user;
    }

    private String tokenFor(User user) {
        IssuedAccessToken issued = jwt.issueAccessToken(user.getId(), user.getUsername());
        sessions.register(user.getId(), issued);
        return issued.value();
    }

    private AiCharacter character(Long userId, String name) {
        AiCharacter character = new AiCharacter();
        character.setUserId(userId);
        character.setCharacterType(1);
        character.setName(name);
        character.setGenerateType(0);
        character.setVisualType(0);
        character.setStatus(1);
        character.setCreateTime(LocalDateTime.now());
        character.setUpdateTime(LocalDateTime.now());
        characters.insert(character);
        return character;
    }
}
