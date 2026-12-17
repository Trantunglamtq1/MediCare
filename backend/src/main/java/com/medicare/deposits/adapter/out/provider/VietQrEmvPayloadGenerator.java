package com.medicare.deposits.adapter.out.provider;

import com.medicare.deposits.application.port.out.QrPayloadGenerator;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * Generates an EMVCo / VietQR (NAPAS IBFT 247) TLV payload with CRC-16/CCITT-FALSE checksum.
 * Swappable behind {@link QrPayloadGenerator} for external payment gateways.
 */
@Component
public class VietQrEmvPayloadGenerator implements QrPayloadGenerator {
    private static final String NAPAS_AID = "A000000727";
    private static final String SERVICE_ACCOUNT_TRANSFER = "QRIBFTTA";

    @Override
    public String generateVietQr(String bankBin, String accountNumber, long amountMinor, String transferContent) {
        String beneficiary = tlv("00", bankBin.trim()) + tlv("01", accountNumber.trim());
        String merchantAccount = tlv("00", NAPAS_AID) + tlv("01", beneficiary) + tlv("02", SERVICE_ACCOUNT_TRANSFER);
        String sanitizedPurpose = sanitizeAscii(transferContent, 50);
        String additionalData = tlv("08", sanitizedPurpose);

        String body = tlv("00", "01")
                + tlv("01", "12")
                + tlv("38", merchantAccount)
                + tlv("53", "704")
                + tlv("54", Long.toString(amountMinor))
                + tlv("58", "VN")
                + tlv("62", additionalData)
                + "6304";
        return body + crc16CcittFalse(body);
    }

    private static String tlv(String tag, String value) {
        return tag + String.format("%02d", value.length()) + value;
    }

    private static String sanitizeAscii(String value, int maxLength) {
        String clean = value == null ? "" : value.replaceAll("[^A-Za-z0-9 ._-]", "").trim();
        return clean.length() > maxLength ? clean.substring(0, maxLength) : clean;
    }

    public static String crc16CcittFalse(String input) {
        byte[] bytes = input.getBytes(StandardCharsets.US_ASCII);
        int crc = 0xFFFF;
        for (byte b : bytes) {
            crc ^= (b & 0xFF) << 8;
            for (int i = 0; i < 8; i++) {
                if ((crc & 0x8000) != 0) {
                    crc = ((crc << 1) ^ 0x1021) & 0xFFFF;
                } else {
                    crc = (crc << 1) & 0xFFFF;
                }
            }
        }
        return String.format("%04X", crc);
    }
}
