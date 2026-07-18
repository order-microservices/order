package com.kasjan.order.grpc;

import com.kasjan.command.proto.Payment;
import com.kasjan.command.proto.PaymentServiceGrpc;
import io.grpc.ManagedChannel;
import io.micronaut.grpc.annotation.GrpcChannel;
import jakarta.inject.Singleton;
import java.util.concurrent.TimeUnit;

@Singleton
public class PaymentClient {

  private final PaymentServiceGrpc.PaymentServiceBlockingStub paymentServiceBlockingStub;

  public PaymentClient(@GrpcChannel("payment-service") final ManagedChannel channel) {
    this.paymentServiceBlockingStub = PaymentServiceGrpc.newBlockingStub(channel);
  }

  public void authorizePayment(final Payment.PaymentCommand command) {
    final var defaultCommandResponse = paymentServiceBlockingStub.withDeadlineAfter(10, TimeUnit.SECONDS)
        .validatePayment(command);
    if (!defaultCommandResponse.getSuccess()) {
      throw new RuntimeException(defaultCommandResponse.getErrorMsg());
    }
  }

  public void voidPayment(final Payment.PaymentCommand command) {
    final var defaultCommandResponse = paymentServiceBlockingStub.withDeadlineAfter(10, TimeUnit.SECONDS)
        .voidPayment(command);
    if (!defaultCommandResponse.getSuccess()) {
      throw new RuntimeException(defaultCommandResponse.getErrorMsg());
    }
  }
}
