package com.medicare.booking.domain;
import java.time.Instant; import java.util.regex.Pattern;
public final class BookingRules { private static final Pattern KEY=Pattern.compile("[A-Za-z0-9._:-]{8,100}"); private BookingRules(){}
 public static String key(String k){if(k==null||!KEY.matcher(k).matches())throw new BookingFailure("INVALID_INPUT");return k;}
 public static void interval(long from,long to,long now){if(from<=now||to<=from)throw new BookingFailure("INVALID_INPUT");}
 public static String reason(String r){if(r==null||r.isBlank())return null;String x=r.trim();if(x.length()>1000)throw new BookingFailure("INVALID_INPUT");return x;}
}
