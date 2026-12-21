package io.quarkusdroneshop.infrastructure;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.quarkus.runtime.annotations.RegisterForReflection;

@RegisterForReflection
public class RewardEvent {

    @JsonProperty("customerName")
    public String customerName;

    @JsonProperty("orderId")
    public String orderId;

    @JsonProperty("rewardAmount")
    public int rewardAmount;
}
