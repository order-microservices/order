package com.kasjan.order.controller;

import com.kasjan.order.model.OrderDto;
import com.kasjan.order.service.OrderService;
import com.kasyan.common.Headers;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/order/")
public class OrderController {

  private final OrderService orderService;

  @PostMapping("/create")
  public ResponseEntity<OrderDto> create(@RequestBody final OrderDto order, @RequestHeader(Headers.X_RAY_ID) final String rayId) {
    MDC.put(Headers.X_RAY_ID, rayId);
    final HttpHeaders httpHeaders = new HttpHeaders();
    httpHeaders.add(Headers.X_RAY_ID, rayId);
    return new ResponseEntity<>(orderService.create(order), httpHeaders, HttpStatus.OK);
  }
}
