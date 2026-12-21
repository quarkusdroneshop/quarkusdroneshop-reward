package io.quarkusdroneshop.application;

import io.quarkusdroneshop.domain.valueobjects.OrderIn;
import io.quarkusdroneshop.domain.valueobjects.OrderUp;
import io.quarkusdroneshop.infrastructure.RewardEvent;
import jakarta.enterprise.context.ApplicationScoped;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

@ApplicationScoped
public class RewardService {

    private static final Logger logger = LoggerFactory.getLogger(RewardService.class);

    private static final BigDecimal THRESHOLD = new BigDecimal("100.00");
    private static final BigDecimal RATE = new BigDecimal("0.10");

    private final Map<String, Set<String>> fulfilledItemsByOrder = new ConcurrentHashMap<>();
    private final Set<String> processedOrders = Collections.newSetFromMap(new ConcurrentHashMap<>());

    public void process(OrderIn input, Consumer<OrderUp> output) {
        if (input.orderId() == null || input.orderId().isBlank()) {
            logger.warn("orderId がありません。イベントを破棄します: {}", input);
            return;
        }
        if (input.itemId() == null || input.itemId().isBlank()) {
            logger.warn("itemId がありません。イベントを破棄します: {}", input);
            return;
        }
        if (!"FULFILLED".equals(input.workStatus())) {
            logger.debug("workStatus が FULFILLED ではありません: {} (status={})", input.orderId(), input.workStatus());
            return;
        }

        String orderId = input.orderId();

        if (processedOrders.contains(orderId)) {
            logger.debug("注文 {} は既に処理済みです。重複をスキップします", orderId);
            return;
        }

        Set<String> fulfilledItems = fulfilledItemsByOrder.computeIfAbsent(orderId, k -> ConcurrentHashMap.newKeySet());
        boolean added = fulfilledItems.add(input.itemId());
        if (!added) {
            logger.debug("itemId {} は注文 {} ですでに集計済みです", input.itemId(), orderId);
            return;
        }

        int itemCount = input.orderItemCount() != null ? input.orderItemCount().intValue() : 0;
        if (fulfilledItems.size() < itemCount) {
            logger.debug("注文 {} の完了待ち: {}/{} 明細が FULFILLED", orderId, fulfilledItems.size(), itemCount);
            return;
        }

        processedOrders.add(orderId);

        if (input.loyaltyMemberId() == null || input.loyaltyMemberId().isBlank()) {
            logger.debug("会員 ID がありません。リワードを付与しません: orderId={}", orderId);
            return;
        }

        if (input.orderTotal() == null) {
            logger.debug("注文合計が null です。リワードを付与しません: orderId={}", orderId);
            return;
        }

        if (input.orderTotal().compareTo(THRESHOLD) < 0) {
            logger.debug("注文合計 {} は閾値 {} 未満です。リワードを付与しません: orderId={}",
                    input.orderTotal(), THRESHOLD, orderId);
            return;
        }

        int rewardPoints = input.orderTotal()
                .multiply(RATE)
                .setScale(0, RoundingMode.DOWN)
                .intValueExact();

        OrderUp result = new OrderUp(
                input.loyaltyMemberId(),
                orderId,
                rewardPoints
        );

        logger.info("リワード付与: member={}, order={}, points={}",
                input.loyaltyMemberId(), orderId, rewardPoints);

        output.accept(result);
    }
}
