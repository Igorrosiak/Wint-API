package com.wint.support;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** Base for tests that run the whole application against a real PostgreSQL. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({PostgresContainerConfig.class, S3MockContainerConfig.class, MailpitContainerConfig.class})
public abstract class IntegrationTest {

  @Autowired
  protected MockMvc mvc;

  @Autowired
  protected JdbcTemplate jdbc;

  @Autowired
  protected Mailbox mailbox;

  protected TestUsers users() {
    return new TestUsers(mvc, jdbc);
  }
}
