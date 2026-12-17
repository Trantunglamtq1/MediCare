package com.medicare.identity.application.port.out;

import java.util.function.Supplier;

public interface Transactions { <T> T required(Supplier<T> work); }
