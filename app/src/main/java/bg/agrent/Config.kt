package bg.agrent

import bg.agrent.BuildConfig

/**
 * Everything environment-specific, in one place.
 *
 * `redirectUri`'s scheme must agree in THREE places or sign-in fails with
 * `redirect_uri_not_allowed`:
 *   1. here (from BuildConfig, set in app/build.gradle.kts),
 *   2. the `<data android:scheme>` intent-filter in AndroidManifest.xml,
 *   3. the server's NATIVE_AUTH_REDIRECT_ALLOWLIST.
 *
 * (3) was appended and verified on 2026-09-20: the start endpoint answers 307
 * for this scheme, and an unlisted scheme still answers 400 — both checked,
 * because a positive alone cannot tell "enforcing" from "disabled".
 */
object Config {
    val baseUrl: String = BuildConfig.BASE_URL
    val redirectScheme: String = BuildConfig.AUTH_SCHEME
    val redirectUri: String = "$redirectScheme://auth/callback"

    /** The tenant slug from the web URL: app.agrent.bg/t/<slug>/journal.
     *  Hard-coded for the slice; a real build reads it from /api/auth/me. */
    const val TENANT_SLUG = "agrent"
}
