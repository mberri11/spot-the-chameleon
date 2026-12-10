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

/** The answer to "may I buy this?": the row to insert, or why not. */
sealed interface SpendDecision {
    data class Allowed(val entry: LedgerEntry) : SpendDecision

    data object TooFewCrickets : SpendDecision

    data object AlreadyUnlocked : SpendDecision
}

/**
 * Crickets rules (LOGIC L5 + kit decision): pure functions over the ledger. Balance is the sum of
 * the ledger, never below 0, never stored. Each rule has one body; the list overloads and the
 * SUM / reason-set overloads (what the database reads) share it.
 */
object Crickets {
    const val INSTALL_GRANT = 6
    const val HIDE_REWARD = 10
    const val REWARDED_REWARD = 10

    /** floor(cleared ÷ 2): +1 for every 2 levels cleared in a Hunt run. */
    private const val LEVELS_PER_CRICKET = 2

    /** Balance from SUM(amount): never below 0. */
    fun balanceOfSum(sum: Int): Int = sum.coerceAtLeast(0)

    fun balance(entries: List<LedgerEntry>): Int = balanceOfSum(entries.sumOf { it.amount })

    /** The +6 a new install starts with; null once the ledger has an install row. */
    fun installGrant(hasInstallRow: Boolean, nowMs: Long): LedgerEntry? =
        if (hasInstallRow) null else LedgerEntry(INSTALL_GRANT, LedgerReason.INSTALL, nowMs)

    fun installGrant(entries: List<LedgerEntry>, nowMs: Long): LedgerEntry? =
        installGrant(entries.any { it.reason == LedgerReason.INSTALL }, nowMs)

    fun huntCrickets(levelsCleared: Int): Int = levelsCleared.coerceAtLeast(0) / LEVELS_PER_CRICKET

    fun huntEarn(levelsCleared: Int, nowMs: Long): LedgerEntry? =
        huntCrickets(levelsCleared).takeIf { it > 0 }?.let { LedgerEntry(it, LedgerReason.HUNT_LEVELS, nowMs) }

    /** Today's Hide finished or left: +10, any score. */
    fun hideEarn(nowMs: Long): LedgerEntry = LedgerEntry(HIDE_REWARD, LedgerReason.HIDE, nowMs)

    /** Rewarded video from the crickets sheet: +10 (credit only in onUserEarnedReward). */
    fun rewardedEarn(nowMs: Long): LedgerEntry = LedgerEntry(REWARDED_REWARD, LedgerReason.REWARDED, nowMs)

    fun canAfford(balance: Int, purchase: Purchase): Boolean = balance >= purchase.cost

    fun canAfford(entries: List<LedgerEntry>, purchase: Purchase): Boolean = canAfford(balance(entries), purchase)

    /** Refuses an unlock that is already owned, then a balance below the price. */
    fun spend(balance: Int, unlocked: Set<Mode>, purchase: Purchase, nowMs: Long): SpendDecision = when {
        purchase.unlocks != null && purchase.unlocks in unlocked -> SpendDecision.AlreadyUnlocked
        !canAfford(balance, purchase) -> SpendDecision.TooFewCrickets
        else -> SpendDecision.Allowed(LedgerEntry(-purchase.cost, purchase.reason, nowMs))
    }

    fun spend(entries: List<LedgerEntry>, purchase: Purchase, nowMs: Long): SpendDecision =
        spend(balance(entries), modes(entries), purchase, nowMs)

    /** HUNT + every mode with an unlock_* row in the ledger. */
    fun modesOf(reasons: Set<LedgerReason>): Set<Mode> = buildSet {
        add(Mode.HUNT)
        Purchase.entries.forEach { p -> if (p.unlocks != null && p.reason in reasons) add(p.unlocks) }
    }

    fun modes(entries: List<LedgerEntry>): Set<Mode> = modesOf(entries.mapTo(HashSet()) { it.reason })
}
