package bg.agrent.guards

/**
 * The registry. GuardRegistryTest fails when a `…Guard` object exists under guards/src/main and
 * is not listed here, so a guard cannot be written and silently never run.
 */
object Guards {
    val all: List<Guard> = listOf(
        CredentialsGuard,
        GitHygieneGuard,
        ModuleWiringGuard,
        WorkflowShapeGuard,
        DatesGuard,
        PaletteGuard,
        InterpunctGuard,
        CommodityNameGuard,
        FarmPathGuard,
        ListChromeGuard,
        FormSurfaceGuard,
        AppRoutesGuard,
        TestLabMatrixGuard,
    )
}
