package com.kasjan.order.task.command;

import com.kasjan.command.proto.Restaurant;
import com.kasjan.flow.Finish;
import com.kasjan.model.Context;
import com.kasjan.order.grpc.RestaurantClient;
import com.kasjan.order.task.Tasks;
import com.kasjan.order.task.WithTaskId;
import jakarta.inject.Singleton;

@Singleton
public class SendUnassingCourierCommand implements WithTaskId<Restaurant.UnassingCourierCommand> {

  private final RestaurantClient restaurantClient;

  public SendUnassingCourierCommand(final RestaurantClient restaurantClient) {
    this.restaurantClient = restaurantClient;
  }

  @Override
  public Tasks getTask() {
    return Tasks.OUTBOX_SEND_UNASSIGN_COURIER;
  }

  @Override
  public Finish handle(final Context<Restaurant.UnassingCourierCommand> context) {
    restaurantClient.unassingCourier(context.getData());
    return Finish.SUCCESS;
  }

  @Override
  public Class<Restaurant.UnassingCourierCommand> dataClazz() {
    return Restaurant.UnassingCourierCommand.class;
  }
}
