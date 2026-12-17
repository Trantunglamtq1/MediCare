package com.medicare.specialties.application.port.out;
import java.util.function.Supplier;
public interface SpecialtyTransactions { <T>T required(Supplier<T> work); }
