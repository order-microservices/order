package com.kasjan.order.task.command;

import com.kasjan.command.proto.Courier;
import com.kasjan.flow.Finish;
import com.kasjan.model.Context;
import com.kasjan.order.grpc.CourierClient;
import com.kasjan.order.task.Tasks;
import com.kasjan.order.task.WithTaskId;
import jakarta.inject.Singleton;

@Singleton
public class SendAssignCourierCommand implements WithTaskId<Courier.AssignCourierCommand> {

  private final CourierClient courierClient;

  public SendAssignCourierCommand(final CourierClient courierClient) {
    this.courierClient = courierClient;
  }

  @Override
  public Finish handle(final Context<Courier.AssignCourierCommand> context) {
    courierClient.assignCourier(context.getData());
    return Finish.SUCCESS;
  }

  @Override
  public Class<Courier.AssignCourierCommand> dataClazz() {
    return Courier.AssignCourierCommand.class;
  }

  @Override
  public Tasks getTask() {
    return Tasks.OUTBOX_SEND_ASSIGN_COURIER;
  }
}
