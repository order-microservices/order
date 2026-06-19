package com.kasjan.order.controller;

import com.kasjan.order.model.OrderDto;
import com.kasjan.order.service.OrderService;
import com.kasjan.common.Headers;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Header;
import io.micronaut.http.annotation.Post;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.authentication.Authentication;
import org.slf4j.MDC;

@Controller(value = "/api/order/", produces = "application/json")
public class OrderController {

  private final OrderService orderService;

  public OrderController(final OrderService orderService) {
    this.orderService = orderService;
  }

  @Post("/create")
  @Secured("order:create")
  public HttpResponse<OrderDto> create(
      @Body final OrderDto order,
      @Header(Headers.X_RAY_ID) final String rayId,
      final Authentication authentication
  ) {
    MDC.put(Headers.X_RAY_ID, rayId);

    try {
      return HttpResponse.ok(orderService.create(order.withAccountId(authentication.getName())))
          .header(Headers.X_RAY_ID, rayId);
    } finally {
      MDC.clear();
    }
  }
}
