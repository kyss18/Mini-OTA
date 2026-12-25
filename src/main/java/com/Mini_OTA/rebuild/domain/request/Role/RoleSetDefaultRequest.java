package com.Mini_OTA.rebuild.domain.request.Role;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.annotation.JsonDeserialize;
import tools.jackson.databind.deser.std.StdDeserializer;

@Getter
@Setter
public class RoleSetDefaultRequest {

    @NotNull(message = "Role ID is required")
    @JsonDeserialize(using = StrictLongDeserializer.class)
    private Long roleId;

    public static class StrictLongDeserializer extends StdDeserializer<Long> {
        public StrictLongDeserializer() {
            super(Long.class);
        }

        @Override
        public Long deserialize(JsonParser p, DeserializationContext ctxt) {
            if (p.currentToken() == JsonToken.VALUE_NUMBER_INT) {
                return p.getLongValue();
            }
            return (Long) ctxt.handleUnexpectedToken(Long.class, p);
        }
    }
}
