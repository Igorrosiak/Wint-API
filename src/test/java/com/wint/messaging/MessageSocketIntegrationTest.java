package com.wint.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.jayway.jsonpath.JsonPath;
import com.wint.support.IntegrationTest;
import com.wint.support.TestUsers.Session;
import java.net.URI;
import java.time.Duration;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;

/** A real socket against a real server: the handshake, the auth frame and live delivery. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class MessageSocketIntegrationTest extends IntegrationTest {

  private static final Duration WAIT = Duration.ofSeconds(10);

  @LocalServerPort
  int port;

  @Test
  void anAuthenticatedSocketReceivesMessagesAndTypingLive() throws Exception {
    Session ada = users().signUp();
    Session grace = users().signUp();
    Client adaSocket = connect();
    Client graceSocket = connect();
    adaSocket.send("{\"type\":\"auth\",\"token\":\"" + ada.accessToken() + "\"}");
    graceSocket.send("{\"type\":\"auth\",\"token\":\"" + grace.accessToken() + "\"}");
    assertThat(adaSocket.next()).contains("\"type\":\"ready\"");
    assertThat(graceSocket.next()).contains("\"type\":\"ready\"");

    String sent = mvc.perform(post("/api/v1/conversations").header("Authorization", grace.bearer())
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"recipientId\":\"" + ada.id() + "\",\"body\":\"Ao vivo!\"}"))
      .andReturn().getResponse().getContentAsString();
    String conversationId = JsonPath.read(sent, "$.conversationId");

    String frame = adaSocket.next();
    assertThat(JsonPath.<String>read(frame, "$.type")).isEqualTo("message");
    assertThat(JsonPath.<String>read(frame, "$.message.body")).isEqualTo("Ao vivo!");
    // The sender's own tabs get it too, so every open tab shows the conversation.
    assertThat(graceSocket.next()).contains("Ao vivo!");

    graceSocket.send("{\"type\":\"typing\",\"conversationId\":\"" + conversationId + "\"}");
    String typing = adaSocket.next();
    assertThat(JsonPath.<String>read(typing, "$.type")).isEqualTo("typing");
    assertThat(JsonPath.<String>read(typing, "$.userId")).isEqualTo(grace.id().toString());

    adaSocket.send("{\"type\":\"ping\"}");
    assertThat(adaSocket.next()).isEqualTo("{\"type\":\"pong\"}");
  }

  @Test
  void aSocketThatDoesNotAuthenticateIsClosed() throws Exception {
    Client anonymous = connect();
    anonymous.send("{\"type\":\"typing\",\"conversationId\":\"00000000-0000-0000-0000-000000000000\"}");
    assertThat(anonymous.next()).contains("socket.unauthenticated");
    assertThat(anonymous.closed.get(WAIT.toSeconds(), TimeUnit.SECONDS).getCode()).isEqualTo(4401);

    Client forged = connect();
    forged.send("{\"type\":\"auth\",\"token\":\"not-a-token\"}");
    assertThat(forged.next()).contains("socket.unauthenticated");
    assertThat(forged.closed.get(WAIT.toSeconds(), TimeUnit.SECONDS).getCode()).isEqualTo(4401);
  }

  @Test
  void otherSitesCannotOpenASocket() {
    WebSocketHttpHeaders headers = new WebSocketHttpHeaders();
    headers.setOrigin("https://evil.example");
    assertThatThrownBy(() -> new StandardWebSocketClient()
      .execute(new TextWebSocketHandler(), headers, URI.create("ws://localhost:" + port + "/api/v1/ws"))
      .get(WAIT.toSeconds(), TimeUnit.SECONDS))
      .hasStackTraceContaining("403");
  }

  private Client connect() throws Exception {
    Client client = new Client();
    WebSocketHttpHeaders headers = new WebSocketHttpHeaders();
    headers.setOrigin("http://localhost:5173");
    client.session = new StandardWebSocketClient()
      .execute(client, headers, URI.create("ws://localhost:" + port + "/api/v1/ws"))
      .get(WAIT.toSeconds(), TimeUnit.SECONDS);
    return client;
  }

  static final class Client extends TextWebSocketHandler {

    final BlockingQueue<String> frames = new LinkedBlockingQueue<>();
    final CompletableFuture<CloseStatus> closed = new CompletableFuture<>();
    WebSocketSession session;

    void send(String frame) throws Exception {
      session.sendMessage(new TextMessage(frame));
    }

    String next() throws InterruptedException {
      String frame = frames.poll(WAIT.toSeconds(), TimeUnit.SECONDS);
      assertThat(frame).as("a frame within %s", WAIT).isNotNull();
      return frame;
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
      frames.add(message.getPayload());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
      closed.complete(status);
    }
  }
}
