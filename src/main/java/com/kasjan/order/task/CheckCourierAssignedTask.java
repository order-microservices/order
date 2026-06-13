package com.kasjan.order.task;

import com.kasjan.flow.Finish;
import com.kasjan.model.Context;
import jakarta.inject.Singleton;

@Singleton
public class CheckCourierAssignedTask extends AbstractOrderTask {

  @Override
  public Finish handle(final Context<String> context) {
    return null;
  }
}
