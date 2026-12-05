package com.medicare.identity.application.port.out;

public interface LoginThrottle { void reserve(String normalizedEmail); }
