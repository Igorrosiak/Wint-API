package com.wint.migration;

import static org.assertj.core.api.Assertions.assertThat;

import com.wint.support.IntegrationTest;
import java.time.LocalDate;
import java.util.Map;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Runs the migrations on an isolated schema seeded with data in the shape the legacy
 * application produced, then checks that V2 converts it instead of failing or losing it.
 */
class LegacyDataMigrationTest extends IntegrationTest {

  private static final String SCHEMA = "legacy_migration_check";
  private static final String ADA = "11111111-1111-1111-1111-111111111111";
  private static final String BOB = "22222222-2222-2222-2222-222222222222";

  @Autowired
  DataSource dataSource;

  private JdbcTemplate jdbc;

  @BeforeEach
  void migrateLegacyData() {
    jdbc = new JdbcTemplate(dataSource);
    jdbc.execute("drop schema if exists " + SCHEMA + " cascade");
    flyway("1").migrate();
    seedLegacyRows();
    flyway("2").migrate();
  }

  @Test
  void usersGetRealDatesRolesAndLowercaseEmails() {
    Map<String, Object> ada = row("users", "id = '" + ADA + "'");

    assertThat(ada.get("birth_date")).hasToString("1990-12-10");
    assertThat(ada.get("role")).isEqualTo("USER");
    assertThat(ada.get("email")).isEqualTo("ada@wint.dev");
    assertThat(row("users", "id = '" + BOB + "'").get("birth_date")).isNull();
  }

  @Test
  void worksAcceptBothLegacyDateFormats() {
    Map<String, Object> work = row("works", "true");

    assertThat(work.get("start_date")).hasToString(LocalDate.of(2023, 1, 1).toString());
    assertThat(work.get("end_date")).hasToString(LocalDate.of(2023, 6, 1).toString());
  }

  @Test
  void blogsKeepContentUnderTheNewColumnNames() {
    Map<String, Object> blog = row("blogs", "true");

    assertThat(blog.get("title")).isEqualTo("Legacy post");
    assertThat(blog.get("published_at")).isNotNull();
  }

  @Test
  void recommendationsWithAResolvableAuthorSurviveAndOthersAreDropped() {
    assertThat(jdbc.queryForObject("select count(*) from " + SCHEMA + ".recommendations", Integer.class)).isEqualTo(1);
    assertThat(row("recommendations", "true").get("author_id")).hasToString(BOB);
  }

  private Flyway flyway(String target) {
    return Flyway.configure()
      .dataSource(dataSource)
      .schemas(SCHEMA)
      .target(target)
      .load();
  }

  private void seedLegacyRows() {
    jdbc.execute("""
      insert into %3$s.users (id, birth_date, email, name, password, role, username) values
        ('%1$s', '1990-12-10', 'Ada@Wint.dev', 'Ada', 'x', 0, 'ada'),
        ('%2$s', 'unknown', 'bob@wint.dev', 'Bob', 'x', null, 'bob');
      insert into %3$s.works (id, end_date, localization, occupations, role, start_date, tags, user_id) values
        (gen_random_uuid(), '01/06/2023', 'Floripa', '{APIs}', 'Dev', '01/01/2023', '{Java}', '%1$s');
      insert into %3$s.blogs (id, content, date, description, name, user_id) values
        (gen_random_uuid(), 'Body', '2024-02-03', 'Desc', 'Legacy post', '%1$s');
      insert into %3$s.recommendations (id, description, relationship, user_who_recommended, user_id) values
        (gen_random_uuid(), 'Great', 'Peer', '%2$s', '%1$s'),
        (gen_random_uuid(), 'Who?', 'Peer', 'Some Name', '%1$s');
      """.formatted(ADA, BOB, SCHEMA));
  }

  private Map<String, Object> row(String table, String condition) {
    return jdbc.queryForMap("select * from " + SCHEMA + "." + table + " where " + condition);
  }
}
