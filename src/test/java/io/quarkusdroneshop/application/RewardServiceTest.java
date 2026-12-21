package io.quarkusdroneshop.application;

import io.quarkusdroneshop.domain.valueobjects.OrderIn;
import io.quarkusdroneshop.domain.valueobjects.OrderUp;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RewardServiceTest {

    private RewardService service;
    private List<OrderUp> results;

    @BeforeEach
    void setUp() {
        service = new RewardService();
        results = new ArrayList<>();
    }

    // --- FR-1: 注文合計が 100 ドル以上のとき、合計の 10% のポイントを付与する ---

    @Test
    @DisplayName("FR-1: 合計 120.00 の注文で 12 ポイントが付与される")
    void fr1_rewardGranted_whenTotalAboveThreshold() {
        OrderIn in = new OrderIn("I1", "O1", "FULFILLED", "M1",
                new BigDecimal("120.00"), 1L);

        service.process(in, results::add);

        assertEquals(1, results.size());
        assertEquals("M1", results.get(0).customerName());
        assertEquals("O1", results.get(0).orderId());
        assertEquals(12, results.get(0).rewardAmount());
    }

    @Test
    @DisplayName("FR-1: 合計 100.00 (ちょうど閾値) のとき 10 ポイントが付与される")
    void fr1_boundary_exactlyThreshold_grantsReward() {
        OrderIn in = new OrderIn("I1", "O1", "FULFILLED", "M1",
                new BigDecimal("100.00"), 1L);

        service.process(in, results::add);

        assertEquals(1, results.size());
        assertEquals(10, results.get(0).rewardAmount());
    }

    @Test
    @DisplayName("FR-1: 合計 99.99 (閾値未満) のとき、リワードは付与されない")
    void fr1_noReward_whenBelowThreshold() {
        OrderIn in = new OrderIn("I1", "O1", "FULFILLED", "M1",
                new BigDecimal("99.99"), 1L);

        service.process(in, results::add);

        assertTrue(results.isEmpty());
    }

    @Test
    @DisplayName("FR-1: ポイントは小数点以下を切り捨てる (109.99 → 10)")
    void fr1_pointsTruncated_whenNotExactMultiple() {
        OrderIn in = new OrderIn("I1", "O1", "FULFILLED", "M1",
                new BigDecimal("109.99"), 1L);

        service.process(in, results::add);

        assertEquals(1, results.size());
        assertEquals(10, results.get(0).rewardAmount());
    }

    // --- FR-2: 付与は注文ごとに 1 回だけ (重複受信しても再付与しない) ---

    @Test
    @DisplayName("FR-2: 同じ注文の完了を重複受信しても、ポイントは何度付け直しても 1 回だけ")
    void fr2_idempotent_duplicateCompletion_notRewardedAgain() {
        OrderIn in = new OrderIn("I1", "O1", "FULFILLED", "M1",
                new BigDecimal("120.00"), 1L);

        service.process(in, results::add);
        service.process(in, results::add);

        assertEquals(1, results.size());
    }

    // --- Acceptance example: 明細 2 件 (60.00 + 60.00)、両方 FULFILLED → 12 ポイント ---

    @Test
    @DisplayName("Acceptance: 明細 2 件 (60+60) 両方 FULFILLED で 12 ポイントを 1 件出力")
    void acceptance_twoItemsBothFulfilled_awardsOnce() {
        OrderIn item1 = new OrderIn("I1", "O1", "FULFILLED", "M1",
                new BigDecimal("120.00"), 2L);
        OrderIn item2 = new OrderIn("I2", "O1", "FULFILLED", "M1",
                new BigDecimal("120.00"), 2L);

        service.process(item1, results::add);
        assertEquals(0, results.size(), "1 明細目だけではまだ付与しない");

        service.process(item2, results::add);
        assertEquals(1, results.size(), "2 明細目で注文完了、1 件のみ出力");
        assertEquals("M1", results.get(0).customerName());
        assertEquals("O1", results.get(0).orderId());
        assertEquals(12, results.get(0).rewardAmount());
    }

    @Test
    @DisplayName("Acceptance: 同一 itemId の再配信は明細数を増やさない")
    void acceptance_duplicateItemId_doesNotIncreaseCount() {
        OrderIn item1a = new OrderIn("I1", "O1", "FULFILLED", "M1",
                new BigDecimal("120.00"), 2L);
        OrderIn item1b = new OrderIn("I1", "O1", "FULFILLED", "M1",
                new BigDecimal("120.00"), 2L);
        OrderIn item2 = new OrderIn("I2", "O1", "FULFILLED", "M1",
                new BigDecimal("120.00"), 2L);

        service.process(item1a, results::add);
        service.process(item1b, results::add);
        assertEquals(0, results.size(), "同一 itemId の再配信では 1 明細目とみなす");

        service.process(item2, results::add);
        assertEquals(1, results.size(), "別 itemId で全明細揃い、付与");
    }

    // --- PRE-1: 注文の合計が 100 ドル以上で、会員 ID がある。違反時は何もせず正常終了 ---

    @Test
    @DisplayName("PRE-1: 会員 ID が null のとき、何もせず正常終了する")
    void pre1_nullMemberId_noRewardNoError() {
        OrderIn in = new OrderIn("I1", "O1", "FULFILLED", null,
                new BigDecimal("120.00"), 1L);

        assertDoesNotThrow(() -> service.process(in, results::add));
        assertTrue(results.isEmpty());
    }

    @Test
    @DisplayName("PRE-1: 会員 ID が空文字のとき、何もせず正常終了する")
    void pre1_blankMemberId_noRewardNoError() {
        OrderIn in = new OrderIn("I1", "O1", "FULFILLED", "",
                new BigDecimal("120.00"), 1L);

        assertDoesNotThrow(() -> service.process(in, results::add));
        assertTrue(results.isEmpty());
    }

    @Test
    @DisplayName("PRE-1: 合計が閾値未満のとき、何もせず正常終了する")
    void pre1_belowThreshold_noRewardNoError() {
        OrderIn in = new OrderIn("I1", "O1", "FULFILLED", "M1",
                new BigDecimal("50.00"), 1L);

        assertDoesNotThrow(() -> service.process(in, results::add));
        assertTrue(results.isEmpty());
    }

    // --- POST-1: 付与したポイント (合計の 10%、小数切り捨て) が 1 回だけ加算されている ---

    @Test
    @DisplayName("POST-1: 付与结果是正確に 1 件で、ポイントは合計の 10% (切り捨て)")
    void post1_exactlyOneOutputWithCorrectPoints() {
        OrderIn in = new OrderIn("I1", "O1", "FULFILLED", "M1",
                new BigDecimal("155.55"), 1L);

        service.process(in, results::add);

        assertEquals(1, results.size(), "出力はちょうど 1 件");
        // 155.55 * 0.10 = 15.555 → 切り捨て → 15
        assertEquals(15, results.get(0).rewardAmount());
    }

    @Test
    @DisplayName("POST-1: 複数明細の注文でも出力は 1 回だけ")
    void post1_multipleItems_singleOutputOnly() {
        OrderIn item1 = new OrderIn("I1", "O1", "FULFILLED", "M1",
                new BigDecimal("200.00"), 3L);
        OrderIn item2 = new OrderIn("I2", "O1", "FULFILLED", "M1",
                new BigDecimal("200.00"), 3L);
        OrderIn item3 = new OrderIn("I3", "O1", "FULFILLED", "M1",
                new BigDecimal("200.00"), 3L);

        service.process(item1, results::add);
        service.process(item2, results::add);
        service.process(item3, results::add);

        assertEquals(1, results.size());
        assertEquals(20, results.get(0).rewardAmount());
    }

    // --- Invariant: 注文の合計が null のときは付与しない ---

    @Test
    @DisplayName("Invariant: orderTotal が null のとき、付与しない")
    void invariant_nullOrderTotal_noReward() {
        OrderIn in = new OrderIn("I1", "O1", "FULFILLED", "M1",
                null, 1L);

        assertDoesNotThrow(() -> service.process(in, results::add));
        assertTrue(results.isEmpty());
    }

    // --- Invariant: 会員 ID や注文 ID が欠けたイベントは捨てる (エラーにしない) ---

    @Test
    @DisplayName("Invariant: orderId が null のとき、破棄してエラーにしない")
    void invariant_nullOrderId_discardedWithoutError() {
        OrderIn in = new OrderIn("I1", null, "FULFILLED", "M1",
                new BigDecimal("120.00"), 1L);

        assertDoesNotThrow(() -> service.process(in, results::add));
        assertTrue(results.isEmpty());
    }

    @Test
    @DisplayName("Invariant: itemId が null のとき、破棄してエラーにしない")
    void invariant_nullItemId_discardedWithoutError() {
        OrderIn in = new OrderIn(null, "O1", "FULFILLED", "M1",
                new BigDecimal("120.00"), 1L);

        assertDoesNotThrow(() -> service.process(in, results::add));
        assertTrue(results.isEmpty());
    }

    // --- workStatus が FULFILLED でないものは無視 ---

    @Test
    @DisplayName("workStatus が REQUESTED のとき、付与しない")
    void nonFulfilledStatus_ignored() {
        OrderIn in = new OrderIn("I1", "O1", "REQUESTED", "M1",
                new BigDecimal("120.00"), 1L);

        service.process(in, results::add);

        assertTrue(results.isEmpty());
    }

    @Test
    @DisplayName("workStatus が OUT_OF_STOCK のとき、付与しない")
    void outOfStockStatus_ignored() {
        OrderIn in = new OrderIn("I1", "O1", "OUT_OF_STOCK", "M1",
                new BigDecimal("120.00"), 1L);

        service.process(in, results::add);

        assertTrue(results.isEmpty());
    }

    // --- 異なる注文は独立して処理される ---

    @Test
    @DisplayName("異なる orderId はそれぞれ独立に付与される")
    void differentOrders_independentRewards() {
        OrderIn o1 = new OrderIn("I1", "O1", "FULFILLED", "M1",
                new BigDecimal("120.00"), 1L);
        OrderIn o2 = new OrderIn("I2", "O2", "FULFILLED", "M2",
                new BigDecimal("200.00"), 1L);

        service.process(o1, results::add);
        service.process(o2, results::add);

        assertEquals(2, results.size());
        assertEquals(12, results.get(0).rewardAmount());
        assertEquals(20, results.get(1).rewardAmount());
    }
}
