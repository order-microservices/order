package com.kasjan.order.task;

import com.kasjan.flow.Handler;

public interface WithTaskId<T> extends Handler<T> {
  Tasks getTask();

  default String getTaskName() {
    return getTask().getName();
  }
}
