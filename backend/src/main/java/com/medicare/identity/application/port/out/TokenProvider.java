package com.medicare.identity.application.port.out;

public interface TokenProvider {
    String generate();
    String digest(String token);
}
