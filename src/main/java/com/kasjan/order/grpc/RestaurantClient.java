package com.kasjan.order.grpc;

import com.kasjan.command.proto.Restaurant;
import com.kasjan.command.proto.RestaurantServiceGrpc;
import io.grpc.ManagedChannel;
import io.micronaut.grpc.annotation.GrpcChannel;
import jakarta.inject.Singleton;

@Singleton
public class RestaurantClient {

  private final RestaurantServiceGrpc.RestaurantServiceBlockingStub stub;

  public RestaurantClient(@GrpcChannel("restaurant-service") final ManagedChannel channel) {
    this.stub = RestaurantServiceGrpc.newBlockingStub(channel);
  }

  public void unassingCourier(final Restaurant.UnassingCourierCommand command) {
    final var defaultCommandResponse = this.stub.unassignCourier(command);
    if (!defaultCommandResponse.getSuccess()) {
      throw new RuntimeException(defaultCommandResponse.getErrorMsg());
    }
  }

  public void assignCourier(final Restaurant.AssignCourierCommand command) {
    final var defaultCommandResponse = this.stub.assignCourier(command);
    if (!defaultCommandResponse.getSuccess()) {
      throw new RuntimeException(defaultCommandResponse.getErrorMsg());
    }
  }

  public void validateRestaurant(final Restaurant.ValidateRestaurantCommand command) {
    final var defaultCommandResponse = this.stub.checkRestaurant(command);
    if (!defaultCommandResponse.getSuccess()) {
      throw new RuntimeException(defaultCommandResponse.getErrorMsg());
    }
  }
}
