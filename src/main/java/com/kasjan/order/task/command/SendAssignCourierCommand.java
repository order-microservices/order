package com.kasjan.order.task.command;

import com.kasjan.command.proto.Restaurant;
import com.kasjan.flow.Finish;
import com.kasjan.model.Context;
import com.kasjan.order.grpc.RestaurantClient;
import com.kasjan.order.task.Tasks;
import com.kasjan.order.task.WithTaskId;
import jakarta.inject.Singleton;

@Singleton
public class SendAssignCourierCommand implements WithTaskId<Restaurant.AssignCourierCommand> {

  private final RestaurantClient restaurantClient;

  public SendAssignCourierCommand(final RestaurantClient restaurantClient) {
    this.restaurantClient = restaurantClient;
  }

  @Override
  public Finish handle(final Context<Restaurant.AssignCourierCommand> context) {
    restaurantClient.assignCourier(context.getData());
    return Finish.SUCCESS;
  }

  @Override
  public Class<Restaurant.AssignCourierCommand> dataClazz() {
    return Restaurant.AssignCourierCommand.class;
  }

  @Override
  public Tasks getTask() {
    return Tasks.OUTBOX_SEND_ASSIGN_COURIER;
  }
}
