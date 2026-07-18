package com.kasjan.order.repository;

import com.kasjan.order.entity.Event;
import io.micronaut.data.jdbc.runtime.JdbcOperations;
import jakarta.inject.Singleton;

@Singleton
public class EventsRepository {

  private final JdbcOperations jdbcOperations;

  public EventsRepository(final JdbcOperations jdbcOperations) {
    this.jdbcOperations = jdbcOperations;
  }

  public int save(final Event event) {
    return jdbcOperations.prepareStatement(
        "INSERT INTO event(event_id, aggregate_id, type, created_at) VALUES (?,?,?,?) ON CONFLICT(event_id) DO NOTHING",
        statement -> {
          statement.setString(1, event.getEventId());
          statement.setString(2, event.getAggregateId());
          statement.setString(3, event.getType().name());
          statement.setTimestamp(4, java.sql.Timestamp.from(event.getCreatedAt()));
          return statement.executeUpdate();
        }
    );
  }
}
