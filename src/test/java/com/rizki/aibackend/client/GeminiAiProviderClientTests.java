package com.rizki.aibackend.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.rizki.aibackend.config.AiBackendProperties;
import com.rizki.aibackend.enums.MessageRole;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class GeminiAiProviderClientTests {

    @Test
    void generateBuildsCleanGeminiRequestAndParsesTextResponse() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://gemini.test");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GeminiAiProviderClient client = new GeminiAiProviderClient(
                builder.build(),
                new AiBackendProperties(
                        new AiBackendProperties.Gemini("test-key", "gemini-2.5-flash", "https://gemini.test"),
                        List.of("gemini-2.5-flash"),
                        20,
                        3000,
                        30000
                )
        );

        server.expect(once(), requestTo("https://gemini.test/v1beta/models/gemini-2.5-flash:generateContent?key=test-key"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(allOf(
                        containsString("\"systemInstruction\""),
                        containsString("\"role\":\"user\""),
                        not(containsString("\"role\":null")),
                        not(containsString("\"systemInstruction\":null"))
                )))
                .andRespond(withSuccess("""
                        {
                          "candidates": [
                            {
                              "content": {
                                "parts": [
                                  { "text": "Hello from Gemini 2.5" }
                                ],
                                "role": "model"
                              },
                              "finishReason": "STOP",
                              "index": 0
                            }
                          ],
                          "usageMetadata": {
                            "promptTokenCount": 7,
                            "candidatesTokenCount": 5,
                            "totalTokenCount": 12
                          },
                          "responseId": "response-123"
                        }
                        """, MediaType.APPLICATION_JSON));

        AiProviderResponse response = client.generate(new AiProviderRequest(
                UUID.randomUUID(),
                "Answer briefly.",
                "gemini-2.5-flash",
                List.of(new AiMessage(MessageRole.USER, "Say hello."))
        ));

        assertThat(response.content()).isEqualTo("Hello from Gemini 2.5");
        assertThat(response.providerRequestId()).isEqualTo("response-123");
        server.verify();
    }
}
