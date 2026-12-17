package com.medicare.foundation.application.port.out;

@FunctionalInterface
public interface DatabaseProbe {
    boolean isAvailable();
}
