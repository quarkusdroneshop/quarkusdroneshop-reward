package io.quarkusdroneshop.infrastructure;

import java.math.BigDecimal;
import java.nio.ByteBuffer;
import org.apache.avro.LogicalTypes;
import org.apache.avro.Schema;
import org.apache.avro.generic.GenericRecord;

/**
 * Avro の GenericRecord から、フィールドを安全に読む部品。
 *
 * <p>自分で、record.get(...) の戻り値を変換しない。特に金額 (decimal) は、bytes で届き、
 * スケール (小数の桁数) をスキーマから読まないと、120.00 が 12000 になる。</p>
 *
 * <ul>
 *   <li>{@link #getString}: 文字列 (Avro の Utf8 も String にする)。無ければ null。</li>
 *   <li>{@link #getLong}: 整数 (int / long)。無ければ null。</li>
 *   <li>{@link #getDecimal}: decimal (bytes)。スキーマのスケールで BigDecimal にする。無ければ null。</li>
 * </ul>
 */
public final class AvroFields {

    private AvroFields() {
    }

    public static String getString(GenericRecord record, String field) {
        Object v = get(record, field);
        return v == null ? null : v.toString();
    }

    public static Long getLong(GenericRecord record, String field) {
        Object v = get(record, field);
        if (v instanceof Number) {
            return ((Number) v).longValue();
        }
        return null;
    }

    public static BigDecimal getDecimal(GenericRecord record, String field) {
        Object v = get(record, field);
        if (v == null) {
            return null;
        }
        if (v instanceof BigDecimal) {
            return (BigDecimal) v;
        }
        if (v instanceof ByteBuffer) {
            ByteBuffer buf = ((ByteBuffer) v).duplicate();
            byte[] bytes = new byte[buf.remaining()];
            buf.get(bytes);
            return new BigDecimal(new java.math.BigInteger(bytes), scaleOf(record, field));
        }
        return null;
    }

    private static Object get(GenericRecord record, String field) {
        if (record == null || record.getSchema().getField(field) == null) {
            return null;
        }
        return record.get(field);
    }

    /** フィールドのスキーマ (union なら null 以外の側) から、decimal のスケールを得る。無ければ 2。 */
    private static int scaleOf(GenericRecord record, String field) {
        Schema s = record.getSchema().getField(field).schema();
        if (s.getType() == Schema.Type.UNION) {
            for (Schema t : s.getTypes()) {
                if (t.getType() != Schema.Type.NULL) {
                    s = t;
                    break;
                }
            }
        }
        if (s.getLogicalType() instanceof LogicalTypes.Decimal) {
            return ((LogicalTypes.Decimal) s.getLogicalType()).getScale();
        }
        return 2;
    }
}
