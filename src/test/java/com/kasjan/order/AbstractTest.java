package com.kasjan.order;

import io.micronaut.core.annotation.NonNull;
import io.micronaut.test.support.TestPropertyProvider;
import java.util.Map;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

public class AbstractTest implements TestPropertyProvider {

  private static final PostgreSQLContainer<?> postgreSQLContainer = new PostgreSQLContainer<>(
      DockerImageName.parse("goodrequestcom/postgis:16-3.4")
          .asCompatibleSubstituteFor("postgres")
  )
      .withDatabaseName("order_test")
      .withUsername("test")
      .withPassword("test")
      .withUrlParam("currentSchema", "order_schema,public")
      .withCommand(
          "postgres",
          "-c", "shared_preload_libraries=pg_cron",
          "-c", "cron.database_name=order_test"
      );

  @Override
  public @NonNull Map<String, String> getProperties() {
    postgreSQLContainer.start();
    return Map.of(
        "datasources.default.url", postgreSQLContainer.getJdbcUrl(),
        "datasources.default.username", postgreSQLContainer.getUsername(),
        "datasources.default.password", postgreSQLContainer.getPassword()
    );
  }
}
