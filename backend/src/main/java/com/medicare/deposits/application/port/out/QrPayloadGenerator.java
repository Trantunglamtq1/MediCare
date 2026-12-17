package com.medicare.deposits.application.port.out;

public interface QrPayloadGenerator {
    String generateVietQr(String bankBin, String accountNumber, long amountMinor, String transferContent);
}
