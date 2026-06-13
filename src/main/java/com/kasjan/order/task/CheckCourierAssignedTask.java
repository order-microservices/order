package com.kasjan.order.task;

import com.kasjan.flow.Finish;
import com.kasjan.model.Context;
import jakarta.inject.Singleton;

@Singleton
public class CheckCourierAssignedTask extends AbstractOrderTask {

  @Override
  public Finish handle(final Context<OrderTask> context) {
    try {
      start(context);
      return new Finish.Success();
    } finally {
      finish();
    }
  }
}
