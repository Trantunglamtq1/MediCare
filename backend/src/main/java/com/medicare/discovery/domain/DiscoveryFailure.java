package com.medicare.discovery.domain;
public final class DiscoveryFailure extends RuntimeException {
    public DiscoveryFailure(String code) { super(code); }
}
