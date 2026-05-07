package com.screencontract.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ApiFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void wechatLoginUnboundThenCreateJoinSessionSummaryHistory() throws Exception {
        mockMvc.perform(
                        post("/api/auth/wechat-login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"code\":\"login-parent-1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bound").value(false));

        MvcResult create =
                mockMvc.perform(
                                post("/api/families")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(
                                                "{\"parentNickname\":\"家长甲\",\"jsCode\":\"login-parent-1\"}"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.joinCode").exists())
                        .andExpect(jsonPath("$.token").exists())
                        .andReturn();

        JsonNode created = objectMapper.readTree(create.getResponse().getContentAsString());
        String joinCode = created.get("joinCode").asText();
        String parentToken = created.get("token").asText();
        long familyId = created.get("familyId").asLong();

        mockMvc.perform(get("/api/me").header("Authorization", "Bearer " + parentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("PARENT"));

        mockMvc.perform(
                        post("/api/auth/wechat-login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"code\":\"login-parent-1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bound").value(true))
                .andExpect(jsonPath("$.token").exists());

        String joinBody =
                "{\"joinCode\":\"" + joinCode + "\",\"childNickname\":\"孩子乙\",\"jsCode\":\"login-child-1\"}";
        MvcResult joined =
                mockMvc.perform(
                                post("/api/families/join")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(joinBody))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.token").exists())
                        .andReturn();

        String childToken =
                objectMapper.readTree(joined.getResponse().getContentAsString()).get("token").asText();

        mockMvc.perform(get("/api/sessions/active").header("Authorization", "Bearer " + childToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        MvcResult started =
                mockMvc.perform(post("/api/sessions/start").header("Authorization", "Bearer " + childToken))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.sessionId").exists())
                        .andReturn();

        long sessionId =
                objectMapper.readTree(started.getResponse().getContentAsString()).get("sessionId").asLong();

        mockMvc.perform(get("/api/sessions/active").header("Authorization", "Bearer " + childToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.sessionId").value(sessionId));

        mockMvc.perform(post("/api/sessions/" + sessionId + "/end").header("Authorization", "Bearer " + childToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durationSeconds").exists());

        mockMvc.perform(
                        get("/api/families/" + familyId + "/summary/today")
                                .header("Authorization", "Bearer " + parentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dailyLimitMinutes").value(60))
                .andExpect(jsonPath("$.sessions").isArray());

        mockMvc.perform(
                        get("/api/families/" + familyId + "/history/daily")
                                .param("days", "7")
                                .header("Authorization", "Bearer " + parentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(
                        get("/api/families/" + familyId + "/history/contract")
                                .param("limit", "10")
                                .header("Authorization", "Bearer " + parentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mockMvc.perform(
                        put("/api/families/" + familyId + "/contract")
                                .header("Authorization", "Bearer " + parentToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"dailyLimitMinutes\":90,\"stickerThemeId\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dailyLimitMinutes").value(90))
                .andExpect(jsonPath("$.stickerThemeId").value(2));
    }
}
