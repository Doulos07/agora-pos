package com.doulos.agora_pos.shared.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.deser.std.StdScalarDeserializer;
import tools.jackson.databind.module.SimpleModule;

@Configuration
public class JacksonConfig {

    @Bean
    public SimpleModule stringTrimmerModule() {
        SimpleModule module = new SimpleModule();
        module.addDeserializer(String.class, new StdScalarDeserializer<>(String.class) {
            @Override
            public String deserialize(JsonParser p, DeserializationContext ctxt) {
                // Rechaza objetos, arrays o tipos no textuales con 400
                if (!p.hasToken(JsonToken.VALUE_STRING)) {
                    return (String) ctxt.handleUnexpectedToken(String.class, p);
                }
                // Recorta espacios y convierte cadenas vacías a null
                String trimmed = p.getString().trim();
                return trimmed.isEmpty() ? null : trimmed;
            }
        });
        return module;
    }
}