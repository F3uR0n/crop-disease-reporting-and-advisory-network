package com.cdran.ai;

import com.cdran.ai.LlmChatClient.ChatReply;
import com.cdran.ai.LlmChatClient.ChatTurn;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Checks the HTTP request sent to an OpenAI-compatible server and how its answer is read (no real API used). */
class OpenAiChatClientTests {

    private HttpServer server;
    private final AtomicReference<String> requestBody = new AtomicReference<>();
    private final AtomicReference<String> authHeader = new AtomicReference<>();
    private volatile int responseStatus = 200;
    private volatile String responseJson = """
            {"id":"x","choices":[{"index":0,"message":{"role":"assistant","content":"  Use clean seed.  "}}],
             "usage":{"prompt_tokens":10,"completion_tokens":5,"total_tokens":15}}""";

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            authHeader.set(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] out = responseJson.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(responseStatus, out.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(out);
            }
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private OpenAiChatClient client(String key) {
        String base = "http://127.0.0.1:" + server.getAddress().getPort() + "/v1/";
        return new OpenAiChatClient(new AiProperties(base, key, null, "test-model", 5));
    }

    @Test
    void sendsModelMessagesAndImageAndReadsAnswer() {
        ChatReply reply = client("sk-test").chat("SYSTEM RULES", List.of(
                ChatTurn.bot("Hello"),
                ChatTurn.userWithImage("What is this?", new byte[] {1, 2, 3}, "image/png")));

        assertThat(reply.text()).isEqualTo("Use clean seed.");
        assertThat(reply.tokensUsed()).isEqualTo(15);
        assertThat(authHeader.get()).isEqualTo("Bearer sk-test");
        assertThat(requestBody.get())
                .contains("\"model\":\"test-model\"")
                .contains("\"role\":\"system\"").contains("SYSTEM RULES")
                .contains("\"role\":\"assistant\"")
                .contains("\"type\":\"image_url\"")
                .contains("data:image/png;base64,AQID");
    }

    @Test
    void httpErrorBecomesAiServiceException() {
        responseStatus = 401;
        responseJson = "{\"error\":{\"message\":\"bad key\"}}";

        assertThatThrownBy(() -> client("wrong").chat("s", List.of(ChatTurn.user("hi"))))
                .isInstanceOf(AiServiceException.class)
                .hasMessageContaining("401");
    }

    @Test
    void notAvailableWithoutKey() {
        OpenAiChatClient noKey = client("");
        assertThat(noKey.isAvailable()).isFalse();
        assertThatThrownBy(() -> noKey.chat("s", List.of(ChatTurn.user("hi"))))
                .isInstanceOf(AiServiceException.class);
    }
}
