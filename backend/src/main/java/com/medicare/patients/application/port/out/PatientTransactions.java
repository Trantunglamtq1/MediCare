package com.medicare.patients.application.port.out;
import java.util.function.Supplier;
public interface PatientTransactions{<T>T required(Supplier<T> work);}
