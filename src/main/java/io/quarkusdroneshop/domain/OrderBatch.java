package io.quarkusdroneshop.domain;

import java.math.BigDecimal;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.quarkus.runtime.annotations.RegisterForReflection;

@RegisterForReflection
@JsonIgnoreProperties(ignoreUnknown = true)
public class OrderBatch {

    @JsonProperty("id")
    public String orderId;

    public String orderSource;
    public String location;
    // ポイント会員の ID。会員でない注文は null (counter が付けるメッセージの loyaltyMemberId)
    public String loyaltyMemberId;

    public List<LineItem> qdca10LineItems;
    public List<LineItem> qdca10proLineItems;

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class LineItem {
        public String item;
        public BigDecimal price;
        public String name;
        // 明細の ID。assembly-order-work (Avro) の itemId と同じ値で、注文と組立の状態を結びつけるキー
        public String itemId;
    }

}
