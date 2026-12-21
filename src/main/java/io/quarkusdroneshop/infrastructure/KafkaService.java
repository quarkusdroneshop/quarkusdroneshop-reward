package io.quarkusdroneshop.infrastructure;

import io.quarkusdroneshop.application.RewardService;
import io.quarkusdroneshop.domain.valueobjects.OrderIn;
import io.quarkusdroneshop.domain.valueobjects.OrderUp;
import io.quarkus.runtime.annotations.RegisterForReflection;
import org.apache.avro.generic.GenericRecord;

import org.eclipse.microprofile.reactive.messaging.Acknowledgment;
import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;
import org.eclipse.microprofile.reactive.messaging.Incoming;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

@ApplicationScoped
@RegisterForReflection
public class KafkaService {

    Logger logger = LoggerFactory.getLogger(KafkaService.class);

    // 送信トピック (rewards) への出力。チャンネル名は、application.properties の
    // mp.messaging.outgoing.rewards と同じにする (変えると、別のトピックに書かれて、届かない)。
    // 型 (Object) は、送る JSON の POJO に変える。項目名と型は、受け取る側 (購読者) が読める形にする。
    @Inject
    @Channel("rewards")
    Emitter<Object> emitter;

    @Inject
    RewardService rewardService;

    // このメソッドに実装する。同じチャンネルを読む @Incoming を別のクラスに作らない (1 チャンネルにつき、購読者は 1 つ)。
    @Incoming("orders-in")
    @Acknowledgment(Acknowledgment.Strategy.PRE_PROCESSING)
    public CompletionStage<Void> onOrderIn(GenericRecord record) {
        return CompletableFuture.runAsync(() -> {
            // upsert のトピック (dataproduct-*) は、削除マーカー (tombstone) が null で届く。読み飛ばす。
            if (record == null) {
                logger.debug("null のレコード (削除マーカー) を読み飛ばしました");
                return;
            }
            // 入力は Avro (Apicurio Registry のスキーマ)。フィールドは、AvroFields で読む (getString / getLong / getDecimal)。
            // 金額 (decimal) を、record.get(...) から自分で変換しない: スケールを誤り、120.00 が 12000 になる。
            // スキーマは src/main/resources/avro/ に置く (Coding Agent が fetch_input_schemas で得て保存する)。
            logger.info("Received Avro record: schema={}", record.getSchema().getFullName());

            OrderIn input = new OrderIn(
                    AvroFields.getString(record, "itemId"),
                    AvroFields.getString(record, "orderId"),
                    AvroFields.getString(record, "workStatus"),
                    AvroFields.getString(record, "loyaltyMemberId"),
                    AvroFields.getDecimal(record, "orderTotal"),
                    AvroFields.getLong(record, "orderItemCount")
            );

            rewardService.process(input, this::sendReward);
        });
    }

    private void sendReward(OrderUp orderUp) {
        RewardEvent event = new RewardEvent();
        event.customerName = orderUp.customerName();
        event.orderId = orderUp.orderId();
        event.rewardAmount = orderUp.rewardAmount();
        emitter.send(event);
    }
}
