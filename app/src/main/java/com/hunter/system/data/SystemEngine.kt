package com.hunter.system.data

import java.time.LocalDate
import java.time.format.DateTimeParseException
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Pure game rules. No Android dependencies, so the ViewModel and the
 * background worker apply exactly the same logic to the save file.
 */
object SystemEngine {

    const val XP_PER_QUEST = 15
    const val POINTS_PER_LEVEL = 3

    // ---------------------------------------------------------------- Levels

    fun xpToNext(level: Int): Int = 100 + (level - 1) * 50

    fun rankFor(level: Int): HunterRank =
        HunterRank.entries.last { level >= it.minLevel }

    fun nextRank(level: Int): HunterRank? =
        HunterRank.entries.firstOrNull { it.minLevel > level }

    fun titleFor(level: Int): String = when {
        level < 5 -> "Newly Awakened"
        level < 10 -> "Gate Initiate"
        level < 20 -> "Dungeon Runner"
        level < 35 -> "Raid Vanguard"
        level < 50 -> "Iron Discipline"
        level < 75 -> "Gatebreaker"
        else -> "Sovereign of Habit"
    }

    /** Adds XP and resolves any number of level-ups. Returns the new player and levels gained. */
    fun addXp(player: PlayerState, amount: Int): Pair<PlayerState, Int> {
        var level = player.level
        var xp = player.xp + amount
        var gained = 0
        while (xp >= xpToNext(level)) {
            xp -= xpToNext(level)
            level++
            gained++
        }
        return player.copy(
            level = level,
            xp = xp,
            statPoints = player.statPoints + gained * POINTS_PER_LEVEL
        ) to gained
    }

    // ---------------------------------------------------------------- Quests

    /** Targets grow 4% per level (capped at 3x), rounded to friendly numbers. */
    fun scaledTarget(base: Int, level: Int): Int {
        if (base <= 1) return 1 + (level - 1) / 15
        val factor = (1.0 + 0.04 * (level - 1)).coerceAtMost(3.0)
        val raw = base * factor
        val rounded = if (base >= 20) ((raw / 5.0).roundToInt() * 5) else raw.roundToInt()
        return max(base, rounded)
    }

    fun questFromTemplate(t: QuestTemplate, level: Int): Quest = Quest(
        title = t.title,
        category = t.category,
        baseTarget = t.baseTarget,
        target = if (t.scales) scaledTarget(t.baseTarget, level) else t.baseTarget,
        unit = t.unit,
        stat = t.stat,
        scales = t.scales,
        isCustom = false
    )

    fun defaultQuests(level: Int): List<Quest> =
        DefaultData.defaultTemplates.map { questFromTemplate(it, level) }

    /** Balanced set: exactly one quest from each category, targets scaled to level. */
    fun generateQuests(level: Int, random: Random = Random.Default): List<Quest> =
        QuestCategory.entries.map { category ->
            val pool = DefaultData.templatePool[category].orEmpty()
            val template = if (pool.isEmpty()) DefaultData.defaultTemplates.first { it.category == category }
            else pool.random(random)
            questFromTemplate(template, level)
        }

    fun resetForNewDay(quests: List<Quest>, level: Int): List<Quest> = quests.map { q ->
        q.copy(
            progress = 0,
            xpAwarded = false,
            target = if (q.scales && !q.isCustom) scaledTarget(q.baseTarget, level) else q.target
        )
    }

    fun newSave(today: LocalDate): SaveData = SaveData(
        player = PlayerState(hunterName = DefaultData.DEFAULT_NAME),
        quests = defaultQuests(1),
        questDate = today.toString(),
        penaltyPool = DefaultData.penaltyPool()
    )

    // ---------------------------------------------------------------- Day rollover / penalty

    data class RolloverResult(
        val data: SaveData,
        val dayChanged: Boolean,
        val penaltyTriggered: Boolean
    )

    private fun parseDate(value: String?): LocalDate? = try {
        value?.let { LocalDate.parse(it) }
    } catch (e: DateTimeParseException) {
        null
    }

    fun pickPenalty(pool: List<PenaltyTask>, random: Random = Random.Default): PenaltyTask =
        pool.ifEmpty { DefaultData.penaltyPool() }.random(random)

    /**
     * Called on app start, on resume, every second while the app is open (only acts when
     * the date changed) and from WorkManager. If the previous quest day closed without a
     * Daily Clear (or whole days were skipped), the Penalty Zone is activated.
     */
    fun rollover(save: SaveData, today: LocalDate, random: Random = Random.Default): RolloverResult {
        val questDate = parseDate(save.questDate) ?: today
        if (!questDate.isBefore(today)) return RolloverResult(save, dayChanged = false, penaltyTriggered = false)

        val clearedQuestDay = save.lastClearDate == save.questDate
        val skippedWholeDays = questDate.plusDays(1).isBefore(today)
        val failed = !save.penalty.active &&
            save.quests.isNotEmpty() &&
            (!clearedQuestDay || skippedWholeDays)

        val player = if (failed) save.player.copy(streak = 0) else save.player
        val penalty = if (failed) {
            PenaltyState(
                active = true,
                task = pickPenalty(save.penaltyPool, random),
                progress = 0,
                timerEndMillis = null,
                triggeredOn = today.toString()
            )
        } else save.penalty

        val next = save.copy(
            player = player,
            quests = resetForNewDay(save.quests, player.level),
            questDate = today.toString(),
            penalty = penalty
        )
        return RolloverResult(next, dayChanged = true, penaltyTriggered = failed)
    }

    /** Debug helper: pretends yesterday ended with incomplete quests, then runs the real rollover. */
    fun simulateMidnightFailure(save: SaveData, today: LocalDate, random: Random = Random.Default): RolloverResult {
        val base = if (save.quests.isEmpty()) defaultQuests(save.player.level) else save.quests
        val staged = save.copy(
            quests = base.mapIndexed { i, q -> if (i == 0) q.copy(progress = 0, xpAwarded = false) else q },
            questDate = today.minusDays(1).toString(),
            lastClearDate = null,
            penalty = PenaltyState()
        )
        return rollover(staged, today, random)
    }

    // ---------------------------------------------------------------- Progress & Daily Clear

    data class ProgressOutcome(
        val data: SaveData,
        val questCompleted: Boolean = false,
        val levelsGained: Int = 0,
        val reward: DailyReward? = null
    )

    fun applyProgress(
        save: SaveData,
        questId: String,
        newProgress: (Quest) -> Int,
        today: LocalDate
    ): ProgressOutcome {
        if (save.penalty.active) return ProgressOutcome(save)
        val index = save.quests.indexOfFirst { it.id == questId }
        if (index < 0) return ProgressOutcome(save)

        val original = save.quests[index]
        var quest = original.copy(progress = newProgress(original).coerceIn(0, original.target))
        var player = save.player
        var levels = 0
        var completedNow = false

        if (quest.isComplete && !quest.xpAwarded) {
            quest = quest.copy(xpAwarded = true)
            val (p, gained) = addXp(player, XP_PER_QUEST)
            player = p
            levels += gained
            completedNow = true
        }

        val quests = save.quests.toMutableList().also { it[index] = quest }
        val (cleared, reward) = checkDailyClear(save.copy(player = player, quests = quests), today)
        return ProgressOutcome(
            data = cleared,
            questCompleted = completedNow,
            levelsGained = levels + (reward?.levelsGained ?: 0),
            reward = reward
        )
    }

    /** Grants the Daily Clear reward exactly once per day when every quest is complete. */
    fun checkDailyClear(data: SaveData, today: LocalDate): Pair<SaveData, DailyReward?> {
        val todayStr = today.toString()
        val eligible = !data.penalty.active &&
            data.quests.isNotEmpty() &&
            data.questDate == todayStr &&
            data.lastClearDate != todayStr &&
            data.quests.all { it.isComplete }
        if (!eligible) return data to null

        val p0 = data.player
        val newStreak = p0.streak + 1
        val xp = 100 + p0.level * 10 + min(newStreak, 30) * 5
        val bonusPoints = 1 + if (newStreak % 7 == 0) 2 else 0
        val gains: Map<StatType, Int> = data.quests.groupingBy { it.stat }.eachCount()
        var stats = p0.stats
        gains.forEach { (type, amount) -> stats = stats.plus(type, amount) }

        val (leveled, gained) = addXp(
            p0.copy(
                streak = newStreak,
                bestStreak = max(p0.bestStreak, newStreak),
                totalClears = p0.totalClears + 1,
                statPoints = p0.statPoints + bonusPoints,
                stats = stats
            ),
            xp
        )
        val reward = DailyReward(
            xp = xp,
            statPoints = bonusPoints,
            streak = newStreak,
            statGains = gains,
            levelsGained = gained,
            newLevel = leveled.level
        )
        return data.copy(player = leveled, lastClearDate = todayStr) to reward
    }

    // ---------------------------------------------------------------- Penalty Zone

    fun penaltyDone(state: PenaltyState, nowMillis: Long): Boolean {
        val task = state.task ?: return true
        return when (task.type) {
            PenaltyType.REPS -> state.progress >= task.target
            PenaltyType.TIMER -> state.timerEndMillis != null && nowMillis >= state.timerEndMillis
        }
    }

    fun addPenaltyReps(save: SaveData, amount: Int): SaveData {
        val task = save.penalty.task ?: return save
        if (!save.penalty.active || task.type != PenaltyType.REPS) return save
        val progress = (save.penalty.progress + amount).coerceIn(0, task.target)
        return save.copy(penalty = save.penalty.copy(progress = progress))
    }

    fun startPenaltyTimer(save: SaveData, nowMillis: Long): SaveData {
        val task = save.penalty.task ?: return save
        if (!save.penalty.active || task.type != PenaltyType.TIMER || save.penalty.timerEndMillis != null) return save
        return save.copy(penalty = save.penalty.copy(timerEndMillis = nowMillis + task.target * 60_000L))
    }

    fun clearPenalty(save: SaveData, nowMillis: Long): SaveData? {
        if (!save.penalty.active || !penaltyDone(save.penalty, nowMillis)) return null
        return save.copy(penalty = PenaltyState())
    }
}
