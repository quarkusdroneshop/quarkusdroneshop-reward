package io.quarkusdroneshop.domain.valueobjects;

public record OrderUp(
        String customerName,
        String orderId,
        int rewardAmount
) {
}
