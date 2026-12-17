package com.medicare.booking.application.port.out;
import com.medicare.booking.application.model.*; import java.util.*;
public interface BookingRepository { List<ShiftAvailability> availability(long doctor,long from,long to); Optional<BookingView> findOwned(long user,long id); List<BookingView> listOwned(long user,int page,int size); BookingView book(long user,long shift,long from,long to,String reason,String key,String hash,long now); Optional<BookingView> replay(long user,String key,String hash); }
