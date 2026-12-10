package bg.agrent.app

/**
 * The OAuth redirect URI, and the one place code reads the scheme (P4.1 uses it).
 *
 * The scheme comes from gradle.properties `agrent.authScheme` through BuildConfig, the same
 * property that fills the manifest's intent filter, and it must also be on the server's
 * NATIVE_AUTH_REDIRECT_ALLOWLIST. All three must agree or sign-in fails with
 * `redirect_uri_not_allowed`.
 *
 * It is `bg.agrent.android`, deliberately NOT the applicationId `bg.agrent.app`: that scheme
 * was allowlisted and probed live before the package id was settled, and changing it needs a
 * server env change plus a container recreate.
 */
object AuthRedirect {
    val uri: String = "${BuildConfig.AUTH_SCHEME}://auth/callback"
}
