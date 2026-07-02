package com.ledgerflow.common.event;

/** Bump per-event when a payload shape changes; consumers branch on {@code schemaVersion} to stay backward compatible. */
public final class SchemaVersions {

    public static final int CURRENT = 1;

    private SchemaVersions() {
    }
}
