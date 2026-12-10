package bg.agrent.core

// THROWAWAY (P0.2a gate proof): calls a deprecated function so the warnings gate must go red. Reverted next commit.
@Deprecated("proof only")
internal fun oldThing(): Int = 1

internal fun usesOldThing(): Int = oldThing()
