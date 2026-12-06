package com.medicare.booking.application.usecase;
import com.medicare.booking.application.model.BookingView; import com.medicare.booking.application.port.out.BookingRepository; import com.medicare.booking.domain.*; import java.nio.charset.StandardCharsets; import java.security.MessageDigest; import java.util.HexFormat;
public final class BookAppointment { private final BookingRepository repo; public BookAppointment(BookingRepository repo){this.repo=repo;}
 public BookingView execute(long user,long shift,long from,long to,String reason,String key,long now){if(user<=0||shift<=0)throw new BookingFailure("INVALID_INPUT");BookingRules.interval(from,to,now);String r=BookingRules.reason(reason),k=BookingRules.key(key),h=digest(user+"|"+shift+"|"+from+"|"+to+"|"+(r==null?"":r));var old=repo.replay(user,k,h);if(old.isPresent())return old.get();return repo.book(user,shift,from,to,r,k,h,now);}
 private static String digest(String x){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(x.getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
}
