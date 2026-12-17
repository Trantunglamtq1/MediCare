package com.medicare.identity.application.port.out;

public interface AuditTrail { void append(long actorId, String action, String entityKey); }
