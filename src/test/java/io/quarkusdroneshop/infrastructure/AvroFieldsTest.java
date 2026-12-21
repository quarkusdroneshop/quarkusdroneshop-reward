package io.quarkusdroneshop.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import org.apache.avro.Schema;
import org.apache.avro.generic.GenericData;
import org.apache.avro.generic.GenericRecord;
import org.junit.jupiter.api.Test;

class AvroFieldsTest {

    private static final Schema SCHEMA = new Schema.Parser().parse("""
        {"type":"record","name":"R","fields":[
          {"name":"id","type":["null","string"],"default":null},
          {"name":"n","type":["null","long"],"default":null},
          {"name":"total","type":["null",{"type":"bytes","logicalType":"decimal",
            "precision":12,"scale":2}],"default":null}
        ]}""");

    @Test
    void decimalReadsWithSchemaScale() {
        GenericRecord r = new GenericData.Record(SCHEMA);
        r.put("total", ByteBuffer.wrap(BigInteger.valueOf(12000).toByteArray()));
        assertEquals(new BigDecimal("120.00"), AvroFields.getDecimal(r, "total"));
    }

    @Test
    void missingAndNullFieldsReturnNull() {
        GenericRecord r = new GenericData.Record(SCHEMA);
        assertNull(AvroFields.getString(r, "id"));
        assertNull(AvroFields.getLong(r, "n"));
        assertNull(AvroFields.getDecimal(r, "total"));
        assertNull(AvroFields.getString(r, "存在しない"));
        assertNull(AvroFields.getString(null, "id"));
    }

    @Test
    void readsStringAndLong() {
        GenericRecord r = new GenericData.Record(SCHEMA);
        r.put("id", new org.apache.avro.util.Utf8("O1"));
        r.put("n", 3L);
        assertEquals("O1", AvroFields.getString(r, "id"));
        assertEquals(3L, AvroFields.getLong(r, "n"));
    }
}
