package com.wint.notification.infrastructure;

import com.wint.notification.application.LiveBroadcast;
import com.wint.notification.application.LiveMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Broadcasts over PostgreSQL NOTIFY. Sent inside a transaction, a notification is delivered only
 * if and when it commits, so no instance announces what was rolled back.
 */
@Component
@RequiredArgsConstructor
class PostgresLiveBroadcast implements LiveBroadcast {

  static final String CHANNEL = "wint_live";

  private final JdbcTemplate jdbc;
  private final JsonMapper json;

  @Override
  public void publish(LiveMessage message) {
    jdbc.query("select pg_notify(?, ?)", rows -> null, CHANNEL, json.writeValueAsString(message));
  }
}
