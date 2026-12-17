package com.medicare.discovery.domain;
public final class DiscoveryRules {
    private DiscoveryRules() {}
    public static void patient(SearchActor actor) {
        if (actor == null || !actor.isPatientOnly()) throw new DiscoveryFailure("FORBIDDEN");
    }
    public static void page(int page, int size) {
        if (page < 0 || page > 1000000 || size < 1 || size > 100) throw new DiscoveryFailure("INVALID_INPUT");
    }
    public static String query(String value) {
        String result = value == null ? "" : value.trim();
        if (result.length() > 100 || result.codePoints().anyMatch(Character::isISOControl)) throw new DiscoveryFailure("INVALID_INPUT");
        return result;
    }
    public static void id(long id) { if (id <= 0) throw new DiscoveryFailure("INVALID_INPUT"); }
    public static void optionalId(Long id) { if (id != null) id(id); }
}
