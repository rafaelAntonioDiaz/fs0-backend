package com.geopetrolitixai.fs0.tenant;

import java.util.UUID;

public final class TenantContext {
    private static final ThreadLocal<UUID> CURRENT = new ThreadLocal<>();
    private TenantContext() {}

    public static void setTenantId(UUID id) { CURRENT.set(id); }
    public static UUID getTenantId()        { return CURRENT.get(); }

    public static UUID requireTenantId() {
        UUID id = CURRENT.get();
        if (id == null) throw new IllegalStateException("No tenant in context");
        return id;
    }

    public static void clear() { CURRENT.remove(); }
}