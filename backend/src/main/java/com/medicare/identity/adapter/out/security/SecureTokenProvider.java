package com.medicare.identity.adapter.out.security;

import com.medicare.identity.application.port.out.TokenProvider;
import java.security.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class SecureTokenProvider implements TokenProvider {
    private final SecureRandom random=new SecureRandom();
    @Override public String generate() {
        byte[] bytes=new byte[32]; random.nextBytes(bytes); return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
    @Override public String digest(String token) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8))); }
        catch(NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); }
    }
}
