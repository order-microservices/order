package com.kasjan.order.task.command;

import com.kasjan.command.proto.Restaurant;
import com.kasjan.flow.Finish;
import com.kasjan.model.Context;
import com.kasjan.order.grpc.RestaurantClient;
import com.kasjan.order.task.Tasks;
import com.kasjan.order.task.WithTaskId;
import jakarta.inject.Singleton;

@Singleton
public class SendValidateRestaurantCommand implements WithTaskId<Restaurant.ValidateRestaurantCommand> {

  private final RestaurantClient restaurantClient;

  public SendValidateRestaurantCommand(final RestaurantClient restaurantClient) {
    this.restaurantClient = restaurantClient;
  }

  @Override
  public Tasks getTask() {
    return Tasks.OUTBOX_SEND_VALIDATE_RESTAURANT;
  }

  @Override
  public Finish handle(final Context<Restaurant.ValidateRestaurantCommand> context) {
    restaurantClient.validateRestaurant(context.getData());
    return Finish.SUCCESS;
  }

  @Override
  public Class<Restaurant.ValidateRestaurantCommand> dataClazz() {
    return Restaurant.ValidateRestaurantCommand.class;
  }
}
