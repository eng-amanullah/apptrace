package com.apptrace.core.ui.permissions.overlay

/**
 * Verification confidence status for OEM-specific permission navigation routes.
 */
enum class OemVerificationStatus {
    /** Tested and verified on physical hardware or official ROM build. */
    VERIFIED,

    /** Matches official OEM documentation and dumpsys, with fallback support. */
    PARTIALLY_VERIFIED,

    /** Known from developer community reports, but unverified on hardware. */
    UNVERIFIED,

    /** No known app-specific overlay route exists for this OEM variant. */
    UNSUPPORTED,
}
