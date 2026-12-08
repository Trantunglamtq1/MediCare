package com.medicare.specialties.domain;
import java.util.Locale;
public record Specialty(long id,String code,String name) {
 public static String validCode(String value) {
  if(value==null) throw new SpecialtyFailure("INVALID_INPUT");
  String raw=value.trim();
  if(!raw.matches("[A-Za-z][A-Za-z0-9_-]{0,31}")) throw new SpecialtyFailure("INVALID_INPUT");
  String result=raw.toUpperCase(Locale.ROOT);
  return result;
 }
 public static String validName(String value) {
  if(value==null || value.trim().isEmpty() || value.trim().length()>120 || value.codePoints().anyMatch(Character::isISOControl)) throw new SpecialtyFailure("INVALID_INPUT");
  return value.trim();
 }
 public static void validId(long id) { if(id<=0) throw new SpecialtyFailure("INVALID_INPUT"); }
}
