package bg.agrent.core

/**
 * The build a person is running, named the way the Play internal track names it:
 * «0.1.0 (12.1)» for run 12, attempt 1.
 *
 * This is the Android form of iOS's `AppVersion.text(short:build:)` (agrent-ios#393). On
 * iOS the owner once updated and saw no change, because the build with the fix was still
 * processing and the update had installed the one before it; the app said its version
 * nowhere. Showing it is the cure.
 *
 * CI computes `versionCode = run * 100 + attempt` (P0.3a), so the build is recovered by
 * division. A local build keeps versionCode 1, which is below 100 and shows the name alone.
 */
object AppVersion {
    /** versionCode = run * BUILD_STRIDE + attempt (P0.3a); a local build stays below it. */
    private const val BUILD_STRIDE = 100

    /** Parts of a versionName: major.minor.patch. */
    private const val NAME_PARTS = 3

    /** null when there is no version name, which a real build always has; the row is then
     *  left out rather than showing a blank. */
    fun text(versionName: String?, versionCode: Int): String? {
        val name = versionName?.trim().orEmpty()
        return when {
            name.isEmpty() -> null
            versionCode < BUILD_STRIDE -> name
            else -> "$name (${versionCode / BUILD_STRIDE}.${versionCode % BUILD_STRIDE})"
        }
    }

    /**
     * `"0.1"` from `"0.1.0"`, for the `X-Agrent-Client: android/<major>.<minor>` header P2.1
     * builds. A name that is not `major.minor.patch` throws: the build validates the format,
     * so reaching here with another shape is a bug, not an input to tolerate.
     */
    fun clientMajorMinor(versionName: String): String {
        val parts = versionName.trim().split('.')
        require(parts.size == NAME_PARTS && parts.all { it.isNotEmpty() && it.all(Char::isDigit) }) {
            "versionName must be major.minor.patch, was \"$versionName\""
        }
        return "${parts[0]}.${parts[1]}"
    }
}
