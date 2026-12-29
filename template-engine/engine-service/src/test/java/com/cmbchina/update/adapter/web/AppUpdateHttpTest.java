package com.cmbchina.update.adapter.web;

import com.cmbchina.update.adapter.web.controller.AppUpdateController;
import com.cmbchina.common.web.ApiExceptionHandler;
import com.cmbchina.update.application.AppUpdateService;
import com.cmbchina.update.infrastructure.config.AppUpdateProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.io.InputStream;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AppUpdateHttpTest {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String ENDPOINT = "/v1/app-updates/check";

    @Test
    void matchesTheReleaseCheckFixturesIncludingAnExplicitNullUrl() throws Exception {
        try (InputStream input = getClass().getResourceAsStream("/fixtures/app-update-check.json")) {
            assertNotNull(input);
            for (JsonNode fixture : JSON.readTree(input)) {
                String uosCdnRoot = fixture.has("uosCdnRoot") ? fixture.path("uosCdnRoot").asText() : null;
                MockMvc mvc = mvc(fixture.path("latestAppVersion").asText(),
                        fixture.path("cdnRoot").asText("https://cdn.example.com/releases/"),
                        uosCdnRoot);
                MvcResult result = mvc.perform(post(ENDPOINT).contentType(MediaType.APPLICATION_JSON)
                                .content(JSON.writeValueAsBytes(fixture.get("request"))))
                        .andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                        .andReturn();
                assertEquals(fixture.get("response"), JSON.readTree(result.getResponse().getContentAsByteArray()),
                        fixture.path("name").asText());
            }
        }
    }

    @Test
    void rejectsMissingExtraAndWronglyTypedFieldsWithoutScalarCoercion() throws Exception {
        MockMvc mvc = mvc("1.2.0", "https://cdn.example.com", "https://cdn-uos.example.com");
        for (String request : Arrays.asList("", "null", "{}", "[]", "\"1.0.0\"", "{",
                "{\"currentVersion\":null}", "{\"currentVersion\":123}", "{\"currentVersion\":true}",
                "{\"currentVersion\":[]}", "{\"currentVersion\":{}}",
                "{\"currentVersion\":\"1.0.0\",\"platform\":null}",
                "{\"currentVersion\":\"1.0.0\",\"platform\":123}",
                "{\"currentVersion\":\"1.0.0\",\"platform\":\"win32\"}",
                "{\"currentVersion\":\"1.0.0\",\"platform\":\"macos\"}",
                "{\"currentVersion\":\"1.0.0\",\"platform\":\"windows\",\"extra\":\"x\"}",
                "{\"version\":\"1.0.0\"}")) {
            assertError(mvc, request, 400, "BAD_REQUEST");
        }
    }

    @Test
    void rejectsInvalidSemverAtTheHttpBoundary() throws Exception {
        MockMvc mvc = mvc("1.2.0", "https://cdn.example.com", "https://cdn-uos.example.com");
        for (String version : Arrays.asList("", "1.0", "v1.0.0", "01.0.0", "1.0.0-beta.01", "1.0.0 ")) {
            String request = JSON.createObjectNode().put("currentVersion", version).toString();
            assertError(mvc, request, 400, "BAD_REQUEST");
        }
    }

    @Test
    void returnsUnavailableWhenNoReleaseOrUosUrlIsConfigured() throws Exception {
        MockMvc unconfigured = mvc(null, null, null);
        assertError(unconfigured, "{\"currentVersion\":\"1.0.0\"}", 503, "APP_UPDATE_UNAVAILABLE");
        assertError(unconfigured, "{\"currentVersion\":\"1.0.0\",\"platform\":\"linux\"}", 503, "APP_UPDATE_UNAVAILABLE");
        assertError(unconfigured, "{\"currentVersion\":\"invalid\"}", 400, "BAD_REQUEST");

        MockMvc windowsOnly = mvc("1.2.0", "https://cdn.example.com/releases/", null);
        windowsOnly.perform(post(ENDPOINT).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentVersion\":\"1.0.0\"}"))
                .andExpect(status().isOk());
        windowsOnly.perform(post(ENDPOINT).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentVersion\":\"1.0.0\",\"platform\":\"windows\"}"))
                .andExpect(status().isOk());
        assertError(windowsOnly, "{\"currentVersion\":\"1.0.0\",\"platform\":\"linux\"}", 503, "APP_UPDATE_UNAVAILABLE");
    }

    private static MockMvc mvc(String latestVersion, String downloadUrl, String downloadUrlUos) {
        AppUpdateProperties properties = new AppUpdateProperties();
        properties.setLatestAppVersion(latestVersion);
        properties.setAppDownloadUrl(downloadUrl);
        properties.setAppDownloadUrlUOS(downloadUrlUos);
        properties.afterPropertiesSet();
        return MockMvcBuilders.standaloneSetup(new AppUpdateController(new AppUpdateService(properties)))
                .setControllerAdvice(new ApiExceptionHandler()).build();
    }

    private static void assertError(MockMvc mvc, String request, int expectedStatus, String code) throws Exception {
        MvcResult result = mvc.perform(post(ENDPOINT).contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andReturn();
        assertEquals(expectedStatus, result.getResponse().getStatus(), request);
        JsonNode body = JSON.readTree(result.getResponse().getContentAsByteArray());
        assertEquals(4, body.size());
        assertEquals(code, body.path("code").asText(), request);
        assertTrue(body.path("message").isTextual());
        assertTrue(body.path("details").isObject());
        assertTrue(body.path("traceId").asText().matches("[0-9a-f-]{36}"));
    }
}
