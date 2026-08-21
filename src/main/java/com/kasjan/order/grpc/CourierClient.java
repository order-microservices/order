package com.kasjan.order.grpc;

import com.kasjan.command.proto.Courier;
import com.kasjan.command.proto.CourierServiceGrpc;
import io.grpc.ManagedChannel;
import io.micronaut.grpc.annotation.GrpcChannel;
import jakarta.inject.Singleton;

@Singleton
public class CourierClient {

  private final CourierServiceGrpc.CourierServiceBlockingStub stub;

  public CourierClient(@GrpcChannel("courier-service") final ManagedChannel channel) {
    this.stub = CourierServiceGrpc.newBlockingStub(channel);
  }

  public void unassingCourier(final Courier.UnassingCourierCommand command) {
    final var defaultCommandResponse = this.stub.unassignCourier(command);
    if (!defaultCommandResponse.getSuccess()) {
      throw new RuntimeException(defaultCommandResponse.getErrorMsg());
    }
  }

  public void findCourierForOrder(final Courier.FindCouriersForOrderCommand command) {
    final var defaultCommandResponse = this.stub.findCouriersForOrder(command);
    if (!defaultCommandResponse.getSuccess()) {
      throw new RuntimeException(defaultCommandResponse.getErrorMsg());
    }
  }
}
