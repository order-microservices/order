package com.kasjan.order.entity;

import com.kasjan.common.event.EventType;
import java.time.Instant;
import lombok.Data;

@Data
public class Event {
  private String eventId;
  private String aggregateId;
  private EventType type;
  private Instant createdAt;
}
