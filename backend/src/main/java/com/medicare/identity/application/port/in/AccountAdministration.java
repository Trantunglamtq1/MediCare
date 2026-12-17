package com.medicare.identity.application.port.in;
/** Public account lifecycle boundary; callers supply trusted administrator authorization. */
public interface AccountAdministration {
 long createDoctor(String email,String name,String hash,String phone,long now);
 void updateContact(long userId,String name,String phone);
 void setStatus(long userId,String expectedRole,String status,long now);
}
