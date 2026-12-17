package com.medicare.doctors.application.port.out;
import java.util.function.Supplier;
public interface DoctorTransactions{<T>T required(Supplier<T> work);}
