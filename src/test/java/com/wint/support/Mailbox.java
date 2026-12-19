package com.wint.support;

import static org.awaitility.Awaitility.await;

import com.jayway.jsonpath.JsonPath;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads the emails the application sent, through Mailpit's HTTP API. */
public class Mailbox {

  private static final Pattern TOKEN = Pattern.compile("#token=([A-Za-z0-9_-]+)");

  private final String baseUrl;
  private final HttpClient http = HttpClient.newHttpClient();

  Mailbox(String baseUrl) {
    this.baseUrl = baseUrl;
  }

  public record Message(String subject, String text, String html) {

    /** The token of the link in the message. */
    public String token() {
      Matcher matcher = TOKEN.matcher(text);
      if (!matcher.find()) {
        throw new AssertionError("No link with a token in: " + text);
      }
      return matcher.group(1);
    }
  }

  /** Waits for the messages sent to the address, newest first; delivery is asynchronous. */
  public List<Message> awaitMessages(String to, int atLeast) {
    return await().atMost(Duration.ofSeconds(10)).until(() -> messages(to), found -> found.size() >= atLeast);
  }

  public Message awaitLatest(String to) {
    return awaitMessages(to, 1).getFirst();
  }

  public List<Message> messages(String to) {
    String query = URLEncoder.encode("to:\"" + to + "\"", StandardCharsets.UTF_8);
    String found = get("/api/v1/search?query=" + query);
    List<String> ids = JsonPath.read(found, "$.messages[*].ID");
    return ids.stream().map(id -> {
      String message = get("/api/v1/message/" + id);
      return new Message(JsonPath.read(message, "$.Subject"), JsonPath.read(message, "$.Text"),
        JsonPath.read(message, "$.HTML"));
    }).toList();
  }

  private String get(String path) {
    try {
      HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path)).build();
      return http.send(request, HttpResponse.BodyHandlers.ofString()).body();
    } catch (IOException failure) {
      throw new IllegalStateException(failure);
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException(interrupted);
    }
  }
}
