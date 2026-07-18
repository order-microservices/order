package com.kasjan.order.task.command;

import com.kasjan.command.proto.Payment;
import com.kasjan.flow.Finish;
import com.kasjan.model.Context;
import com.kasjan.order.grpc.PaymentClient;
import com.kasjan.order.task.Tasks;
import com.kasjan.order.task.WithTaskId;
import jakarta.inject.Singleton;

@Singleton
public class SendValidatePaymentCommand implements WithTaskId<Payment.PaymentCommand> {

  private final PaymentClient paymentClient;

  public SendValidatePaymentCommand(final PaymentClient paymentClient) {
    this.paymentClient = paymentClient;
  }

  @Override
  public Finish handle(final Context<Payment.PaymentCommand> context) {
    paymentClient.authorizePayment(context.getData());
    return Finish.SUCCESS;
  }

  @Override
  public Class<Payment.PaymentCommand> dataClazz() {
    return Payment.PaymentCommand.class;
  }

  @Override
  public Tasks getTask() {
    return Tasks.OUTBOX_SEND_VALIDATE_PAYMENT;
  }
}
