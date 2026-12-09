package com.simobr.spotthechameleon.core.domain.crickets

/** A ledger reason; [key] is what Room stores. */
enum class LedgerReason(val key: String) {
    INSTALL("install"),
    HUNT_LEVELS("hunt_levels"),
    HIDE("hide"),
    REWARDED("rewarded"),
    SQUINT("squint"),
    UNLOCK_SPEED("unlock_speed"),
    UNLOCK_WALLPAPER("unlock_wallpaper"),
    ;

    companion object {
        fun fromKey(key: String): LedgerReason = entries.first { it.key == key }
    }
}

/** One crickets ledger row (kit decision: Room holds only these). */
data class LedgerEntry(val amount: Int, val reason: LedgerReason, val timeMs: Long)

/** Game modes. HUNT is always unlocked; the others are bought with crickets. */
enum class Mode { HUNT, SPEED, WALLPAPER }

/** Everything crickets can buy (LOGIC L5 SPEND). */
enum class Purchase(val reason: LedgerReason, val cost: Int, val unlocks: Mode?) {
    SQUINT(LedgerReason.SQUINT, cost = 3, unlocks = null),
    UNLOCK_SPEED(LedgerReason.UNLOCK_SPEED, cost = 40, unlocks = Mode.SPEED),
    UNLOCK_WALLPAPER(LedgerReason.UNLOCK_WALLPAPER, cost = 60, unlocks = Mode.WALLPAPER),
}

/**
 * Crickets rules (LOGIC L5 + kit decision): pure functions over ledger entries. Balance is the sum
 * of the ledger, never below 0, never stored. Earn functions return the row to insert, or null when
 * there is nothing to earn; [spend] returns null when the purchase is not allowed.
 */
object Crickets {
    const val INSTALL_GRANT = 6
    const val HIDE_REWARD = 10
    const val REWARDED_REWARD = 10

    /** floor(cleared ÷ 2): +1 for every 2 levels cleared in a Hunt run. */
    private const val LEVELS_PER_CRICKET = 2

    fun balance(entries: List<LedgerEntry>): Int = entries.sumOf { it.amount }.coerceAtLeast(0)

    /** The +6 a new install starts with; null once the ledger has it. */
    fun installGrant(entries: List<LedgerEntry>, nowMs: Long): LedgerEntry? =
        if (entries.any { it.reason == LedgerReason.INSTALL }) null else LedgerEntry(INSTALL_GRANT, LedgerReason.INSTALL, nowMs)

    fun huntCrickets(levelsCleared: Int): Int = levelsCleared.coerceAtLeast(0) / LEVELS_PER_CRICKET

    fun huntEarn(levelsCleared: Int, nowMs: Long): LedgerEntry? =
        huntCrickets(levelsCleared).takeIf { it > 0 }?.let { LedgerEntry(it, LedgerReason.HUNT_LEVELS, nowMs) }

    /** Today's Hide finished or left: +10, any score. */
    fun hideEarn(nowMs: Long): LedgerEntry = LedgerEntry(HIDE_REWARD, LedgerReason.HIDE, nowMs)

    /** Rewarded video from the crickets sheet: +10 (credit only in onUserEarnedReward). */
    fun rewardedEarn(nowMs: Long): LedgerEntry = LedgerEntry(REWARDED_REWARD, LedgerReason.REWARDED, nowMs)

    fun canAfford(entries: List<LedgerEntry>, purchase: Purchase): Boolean = balance(entries) >= purchase.cost

    /** The spend row, or null if the balance is too low or the mode is already unlocked. */
    fun spend(entries: List<LedgerEntry>, purchase: Purchase, nowMs: Long): LedgerEntry? {
        val mode = purchase.unlocks
        if (mode != null && mode in unlockedModes(entries)) return null
        if (!canAfford(entries, purchase)) return null
        return LedgerEntry(-purchase.cost, purchase.reason, nowMs)
    }

    /** HUNT + every mode with an unlock_* row in the ledger. */
    fun unlockedModes(entries: List<LedgerEntry>): Set<Mode> {
        val reasons = entries.mapTo(HashSet()) { it.reason }
        return buildSet {
            add(Mode.HUNT)
            Purchase.entries.forEach { p -> if (p.unlocks != null && p.reason in reasons) add(p.unlocks) }
        }
    }
}
