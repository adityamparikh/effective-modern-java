package com.acme.orders;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Arrays;
import java.util.Map;

/**
 * Our tiny web layer. It calls a {@link Get} handler with the query string's values, matching each
 * query key to the handler parameter of the same name (the build compiles with -parameters), or to
 * the name given in {@link Param} when one is present.
 */
public final class QueryBinder {

  /** Marks a method as an HTTP GET handler. */
  @Retention(RetentionPolicy.RUNTIME)
  @Target(ElementType.METHOD)
  public @interface Get {
    String value();
  }

  /** Overrides the query key a handler parameter binds to. */
  @Retention(RetentionPolicy.RUNTIME)
  @Target(ElementType.PARAMETER)
  public @interface Param {
    String value();
  }

  private QueryBinder() {}

  /** Finds the handler for {@code path} on {@code handler} and calls it with {@code query}. */
  public static Object dispatch(Object handler, String path, Map<String, String> query) {
    Method method =
        Arrays.stream(handler.getClass().getMethods())
            .filter(candidate -> candidate.isAnnotationPresent(Get.class))
            .filter(candidate -> candidate.getAnnotation(Get.class).value().equals(path))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("404 " + path));
    Object[] arguments =
        Arrays.stream(method.getParameters()).map(parameter -> query.get(keyFor(parameter))).toArray();
    try {
      return method.invoke(handler, arguments);
    } catch (IllegalAccessException | InvocationTargetException e) {
      throw new IllegalStateException("handler failed: " + path, e);
    }
  }

  private static String keyFor(Parameter parameter) {
    Param param = parameter.getAnnotation(Param.class);
    return param != null ? param.value() : parameter.getName();
  }
}
