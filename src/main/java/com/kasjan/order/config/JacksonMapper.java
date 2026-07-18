package com.kasjan.order.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.protobuf.Message;
import com.kasjan.flow.Mapper;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class JacksonMapper implements Mapper {

  private final ObjectMapper objectMapper;

  @Override
  public <T> T read(final byte[] bytes, final Class<T> aClass) {
    try {
      if (Message.class.isAssignableFrom(aClass)) {
        final var builder = (Message.Builder) aClass.getMethod("newBuilder").invoke(null);
        builder.mergeFrom(bytes);
        return aClass.cast(builder.build());
      }
      return objectMapper.readValue(bytes, aClass);
    } catch (IOException | IllegalAccessException | InvocationTargetException | NoSuchMethodException e) {
      throw new RuntimeException(e);
    }
  }

  @Override
  public byte[] write(final Object o) {
    try {
      if (o instanceof Message message) {
        return message.toByteArray();
      }
      return objectMapper.writeValueAsBytes(o);
    } catch (JsonProcessingException e) {
      throw new RuntimeException(e);
    }
  }
}
