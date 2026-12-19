package com.wint.shared.web;

import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverter;
import io.swagger.v3.core.converter.ModelConverterContext;
import io.swagger.v3.core.util.Json;
import io.swagger.v3.oas.models.media.Schema;
import java.lang.reflect.RecordComponent;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

/**
 * Publishes JSpecify nullability in the OpenAPI contract: a record component typed
 * {@code @Nullable} becomes {@code type: [X, "null"]} (or {@code anyOf} for references), so
 * generated clients type it as {@code X | null} instead of trusting it is always present.
 */
@Component
class NullableRecordComponentsConverter implements ModelConverter {

  @Override
  @SuppressWarnings("rawtypes")
  public @Nullable Schema resolve(AnnotatedType type, ModelConverterContext context, Iterator<ModelConverter> chain) {
    Schema resolved = chain.hasNext() ? chain.next().resolve(type, context, chain) : null;
    Class<?> raw = Json.mapper().constructType(type.getType()).getRawClass();
    if (resolved == null || raw == null || !raw.isRecord()) {
      return resolved;
    }
    Schema model = definition(resolved, context);
    if (model != null && model.getProperties() != null) {
      markNullableComponents(raw, model.getProperties());
    }
    return resolved;
  }

  @SuppressWarnings("rawtypes")
  private static void markNullableComponents(Class<?> record, Map<String, Schema> properties) {
    for (RecordComponent component : record.getRecordComponents()) {
      if (component.getAnnotatedType().isAnnotationPresent(Nullable.class)) {
        markNullable(properties, component.getName());
      }
    }
  }

  @SuppressWarnings("rawtypes")
  private static @Nullable Schema definition(Schema resolved, ModelConverterContext context) {
    if (resolved.get$ref() == null) {
      return resolved;
    }
    String name = resolved.get$ref().substring(resolved.get$ref().lastIndexOf('/') + 1);
    return context.getDefinedModels().get(name);
  }

  @SuppressWarnings({"rawtypes", "unchecked"})
  private static void markNullable(Map<String, Schema> properties, String name) {
    Schema property = properties.get(name);
    if (property == null) {
      return;
    }
    if (property.get$ref() != null) {
      // OpenAPI 3.1 serializes `types`, not `type`: with type("null") the branch would come out as {}.
      Schema<Object> nullType = new Schema<>();
      nullType.addType("null");
      properties.put(name, new Schema<>().anyOf(List.of(property, nullType)));
    } else if (property.getTypes() != null) {
      property.addType("null");
    } else if (property.getType() != null) {
      property.addType(property.getType());
      property.addType("null");
    }
  }
}
