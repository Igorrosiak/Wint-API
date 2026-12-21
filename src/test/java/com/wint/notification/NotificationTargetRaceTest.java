package com.wint.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.jayway.jsonpath.JsonPath;
import com.wint.notification.domain.NewNotification;
import com.wint.notification.domain.NotificationRepository;
import com.wint.notification.domain.NotificationType;
import com.wint.support.IntegrationTest;
import com.wint.support.TestUsers.Session;
import java.sql.Connection;
import java.sql.Statement;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

/**
 * A comment deleted while its notification is being written: found by the load tests (write-mix),
 * where the insert used to fail on the foreign key and left the event stuck in the outbox.
 */
class NotificationTargetRaceTest extends IntegrationTest {

  @Autowired
  NotificationRepository notifications;

  @Autowired
  DataSource dataSource;

  @Test
  void aCommentDeletedMidInsertIsSkippedNotFailed() throws Exception {
    Session ada = users().signUp();
    Session grace = users().signUp();
    String post = mvc.perform(post("/api/v1/posts").header("Authorization", ada.bearer())
      .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"Corrida\"}")).andReturn().getResponse()
      .getContentAsString();
    UUID postId = UUID.fromString(JsonPath.read(post, "$.id"));
    String comment = mvc.perform(post("/api/v1/posts/{id}/comments", postId).header("Authorization", grace.bearer())
      .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"Já apago\"}")).andReturn().getResponse()
      .getContentAsString();
    UUID commentId = UUID.fromString(JsonPath.read(comment, "$.id"));

    try (Connection deleting = dataSource.getConnection(); Statement statement = deleting.createStatement()) {
      deleting.setAutoCommit(false);
      statement.execute("delete from comments where id = '" + commentId + "'");
      CompletableFuture<Boolean> insert = CompletableFuture.supplyAsync(() -> notifications.insertOnce(
        new NewNotification(UUID.randomUUID(), ada.id(), grace.id(), NotificationType.POST_COMMENTED, postId,
          commentId, "Já apago", Instant.now())));
      Thread.sleep(300);
      assertThat(insert).as("waits for the delete to finish").isNotDone();
      deleting.commit();

      assertThat(insert.get(10, TimeUnit.SECONDS)).isFalse();
    }
  }
}
