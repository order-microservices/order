package com.kasjan.order.config;

import com.kasjan.flow.RetryStrategy;
import com.kasjan.model.Task;
import com.kasjan.order.task.Tasks;
import java.time.Duration;

public class RetryStrategyImpl implements RetryStrategy {

  @Override
  public long nextIn(final Task task) {
    if (Tasks.fromName(task.getType()).isCheckTask()) {
      return task.getShift();
    }

    final Object retries = task.getRetries();
    return switch (retries) {
      case Integer r when r > 0 && r < 5 -> Duration.ofSeconds(10).toMillis();
      case Integer r when r > 5 && r < 10 -> Duration.ofSeconds(60).toMillis();
      case Integer r when r > 10 && r < 20 -> Duration.ofMinutes(5).toMillis();
      default -> Duration.ofHours(1).toMillis();
    };
  }
}
