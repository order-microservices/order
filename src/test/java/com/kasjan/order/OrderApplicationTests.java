package com.kasjan.order;


import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

@MicronautTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class OrderApplicationTests extends AbstractTest {

  @Test
  void contextLoads() {
  }
}
