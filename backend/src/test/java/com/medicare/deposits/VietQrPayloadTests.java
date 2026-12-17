package com.medicare.deposits;

import com.medicare.deposits.adapter.out.provider.VietQrEmvPayloadGenerator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class VietQrPayloadTests {
    @Test
    void generatesValidEmvCoVietQrPayloadWithCrc16Checksum() {
        var generator = new VietQrEmvPayloadGenerator();
        String payload = generator.generateVietQr("970436", "1029384756", 100_000L, "MEDICARE DEP-12345678");

        assertThat(payload)
                .startsWith("000201010212")
                .contains("A000000727")
                .contains("970436")
                .contains("1029384756")
                .contains("QRIBFTTA")
                .contains("5303704")
                .contains("5406100000")
                .contains("5802VN")
                .contains("MEDICARE DEP-12345678");

        String withoutCrc = payload.substring(0, payload.length() - 4);
        String actualCrc = payload.substring(payload.length() - 4);
        assertThat(withoutCrc).endsWith("6304");
        assertThat(actualCrc).isEqualTo(VietQrEmvPayloadGenerator.crc16CcittFalse(withoutCrc));
    }
}
