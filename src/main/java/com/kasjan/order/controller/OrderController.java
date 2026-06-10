package com.kasjan.order.controller;

import com.kasjan.order.model.OrderDto;
import com.kasjan.order.service.OrderService;
import com.kasyan.common.Headers;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Header;
import io.micronaut.http.annotation.Post;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;

@Controller(value = "/api/order/", produces = "application/json")
@RequiredArgsConstructor
public class OrderController {

  private final OrderService orderService;

  @Post("/create")
  public HttpResponse<OrderDto> create(@Body final OrderDto order, @Header(Headers.X_RAY_ID) final String rayId) {
    MDC.put(Headers.X_RAY_ID, rayId);

    try {
      return HttpResponse.ok(orderService.create(order))
          .header(Headers.X_RAY_ID, rayId);
    } finally {
      MDC.clear();
    }
  }
}
