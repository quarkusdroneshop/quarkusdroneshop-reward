package io.quarkusdroneshop.infrastructure;

import io.quarkusdroneshop.domain.OrderBatch;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import org.apache.kafka.common.serialization.Deserializer;
import tools.jackson.core.JacksonException;

public class OrderTicketDeserializer implements Deserializer<OrderBatch> {

    private final ObjectMapper mapper = new JsonMapper();

    @Override
    public OrderBatch deserialize(String topic, byte[] data) {
        try {
            return mapper.readValue(data, OrderBatch.class);
        } catch (JacksonException e) {
            throw new RuntimeException("Failed to deserialize OrderBatch", e);
        }
    }
}
