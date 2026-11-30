package com.campuscarry.user.entity;

/**
 * A derived, non-persisted status computed from {@link User}'s underlying
 * boolean flags ({@code is_active}, {@code is_locked}, {@code is_email_verified}).
 * We keep the schema's flag-based columns (simple, independently toggleable,
 * audit-friendly) and expose this enum as a convenience view for the API and
 * for authorization checks.
 */
public enum AccountStatus {
    /** Fully active and email-verified; normal operating state. */
    ACTIVE,
    /** Registered but has not yet verified their email address. */
    PENDING_VERIFICATION,
    /** Temporarily locked, e.g. after repeated failed logins or admin action. */
    LOCKED,
    /** Deactivated by an admin or the user themselves; cannot authenticate. */
    SUSPENDED
}
