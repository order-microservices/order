package com.kasjan.order.task.command;

import com.kasjan.command.proto.Courier;
import com.kasjan.flow.Finish;
import com.kasjan.model.Context;
import com.kasjan.order.grpc.CourierClient;
import com.kasjan.order.task.Tasks;
import com.kasjan.order.task.WithTaskId;
import jakarta.inject.Singleton;

@Singleton
public class SendUnassingCourierCommand implements WithTaskId<Courier.UnassingCourierCommand> {

  private final CourierClient courierClient;

  public SendUnassingCourierCommand(final CourierClient courierClient) {
    this.courierClient = courierClient;
  }

  @Override
  public Tasks getTask() {
    return Tasks.OUTBOX_SEND_UNASSIGN_COURIER;
  }

  @Override
  public Finish handle(final Context<Courier.UnassingCourierCommand> context) {
    courierClient.unassingCourier(context.getData());
    return Finish.SUCCESS;
  }

  @Override
  public Class<Courier.UnassingCourierCommand> dataClazz() {
    return Courier.UnassingCourierCommand.class;
  }
}
