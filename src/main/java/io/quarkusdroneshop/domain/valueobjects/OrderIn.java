package io.quarkusdroneshop.domain.valueobjects;

import java.math.BigDecimal;

public record OrderIn(
        String itemId,
        String orderId,
        String workStatus,
        String loyaltyMemberId,
        BigDecimal orderTotal,
        Long orderItemCount
) {
}
