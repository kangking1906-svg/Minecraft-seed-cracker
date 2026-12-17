package io.seedprobe

/** Evidence levels. There is deliberately no "CONFIRMED": that needs an independent world generator. */
enum class Level(val label: String) {
    UNAVAILABLE("No seed data"),
    SUSPECT("Likely hidden or spoofed"),
    REPORTED("Server-reported, single session"),
    CONSISTENT("Server-reported, stable across sessions")
}

data class Verdict(val level: Level, val seed: Long?, val notes: List<String>)

object SeedAnalyzer {
    /** @param seeds seed values reported by StartGame, one per session (same server). */
    fun analyze(seeds: List<Long>): Verdict {
        if (seeds.isEmpty()) return Verdict(Level.UNAVAILABLE, null, listOf("No successful sessions yet."))
        val notes = mutableListOf<String>()
        val distinct = seeds.distinct()
        val seed = seeds.last()
        if (distinct.size > 1) {
            return Verdict(Level.SUSPECT, null, listOf(
                "Seed differs between joins (${distinct.size} distinct values): the server randomizes it. " +
                    "No real seed is exposed."))
        }
        if (seed == 0L || seed == -1L) {
            return Verdict(Level.SUSPECT, null, listOf(
                "Value $seed is a typical placeholder/hidden value. The server does not expose its real seed."))
        }
        if (seed in Int.MIN_VALUE..Int.MAX_VALUE) {
            notes += "Fits in 32 bits. Normal for numeric seeds, so this alone proves nothing."
        } else {
            notes += "Uses the full 64-bit range (low 32 bits: ${seed.toInt()})."
        }
        notes += "A static fake seed would look identical to a real one. Treat it as unverified until " +
            "a separate generator reproduces the world around spawn from this seed."
        return if (seeds.size >= 2)
            Verdict(Level.CONSISTENT, seed, notes + "Identical in ${seeds.size} sessions.")
        else Verdict(Level.REPORTED, seed, notes + "Join again to test stability.")
    }
}
