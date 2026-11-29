package com.hunter.system.data

import kotlinx.serialization.Serializable
import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()

@Serializable
enum class StatType(val label: String, val fullName: String) {
    STR("STR", "Strength"),
    VIT("VIT", "Vitality"),
    INT("INT", "Intelligence"),
    AGI("AGI", "Agility"),
    PER("PER", "Perception")
}

@Serializable
enum class QuestCategory(val label: String) {
    PHYSICAL("Physical"),
    MENTAL("Study / Mental"),
    CONDITIONING("Conditioning"),
    DISCIPLINE("Discipline")
}

@Serializable
enum class HunterRank(val label: String, val minLevel: Int) {
    E("E-Rank", 1),
    D("D-Rank", 10),
    C("C-Rank", 20),
    B("B-Rank", 35),
    A("A-Rank", 50),
    S("S-Rank", 75)
}

@Serializable
data class Stats(
    val strength: Int = 10,
    val vitality: Int = 10,
    val intelligence: Int = 10,
    val agility: Int = 10,
    val perception: Int = 10
) {
    fun get(type: StatType): Int = when (type) {
        StatType.STR -> strength
        StatType.VIT -> vitality
        StatType.INT -> intelligence
        StatType.AGI -> agility
        StatType.PER -> perception
    }

    fun plus(type: StatType, amount: Int = 1): Stats = when (type) {
        StatType.STR -> copy(strength = strength + amount)
        StatType.VIT -> copy(vitality = vitality + amount)
        StatType.INT -> copy(intelligence = intelligence + amount)
        StatType.AGI -> copy(agility = agility + amount)
        StatType.PER -> copy(perception = perception + amount)
    }
}

@Serializable
data class PlayerState(
    val hunterName: String = "Player 01",
    val level: Int = 1,
    val xp: Int = 0,
    val statPoints: Int = 0,
    val stats: Stats = Stats(),
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val totalClears: Int = 0
)

@Serializable
data class Quest(
    val id: String = newId(),
    val title: String,
    val category: QuestCategory,
    val baseTarget: Int,
    val target: Int,
    val progress: Int = 0,
    val unit: String,
    val stat: StatType,
    val scales: Boolean = true,
    val isCustom: Boolean = false,
    val xpAwarded: Boolean = false
) {
    val isComplete: Boolean get() = progress >= target
    val fraction: Float get() = if (target <= 0) 1f else (progress.toFloat() / target).coerceIn(0f, 1f)
}

@Serializable
enum class PenaltyType(val label: String) {
    REPS("Rep-Based"),
    TIMER("Survival Timer")
}

@Serializable
data class PenaltyTask(
    val id: String = newId(),
    val title: String,
    val description: String,
    val type: PenaltyType,
    /** Reps for REPS tasks, minutes for TIMER tasks. */
    val target: Int,
    val unit: String
)

@Serializable
data class PenaltyState(
    val active: Boolean = false,
    val task: PenaltyTask? = null,
    val progress: Int = 0,
    val timerEndMillis: Long? = null,
    val triggeredOn: String? = null
)

@Serializable
data class SystemSettings(
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val warningEnabled: Boolean = true
)

@Serializable
data class SaveData(
    val version: Int = 1,
    val player: PlayerState = PlayerState(),
    val quests: List<Quest> = emptyList(),
    /** ISO date (yyyy-MM-dd) the current quest list belongs to. */
    val questDate: String,
    /** ISO date of the last day on which all daily quests were cleared. */
    val lastClearDate: String? = null,
    val penaltyPool: List<PenaltyTask> = DefaultData.penaltyPool(),
    val penalty: PenaltyState = PenaltyState(),
    val settings: SystemSettings = SystemSettings()
)

/** Outcome of the Daily Clear reward, shown in the holographic reward dialog. */
data class DailyReward(
    val xp: Int,
    val statPoints: Int,
    val streak: Int,
    val statGains: Map<StatType, Int>,
    val levelsGained: Int,
    val newLevel: Int
)

data class QuestTemplate(
    val title: String,
    val category: QuestCategory,
    val baseTarget: Int,
    val unit: String,
    val stat: StatType,
    val scales: Boolean = true
)

object DefaultData {
    const val DEFAULT_NAME = "Player 01"

    /** The four pre-loaded daily quests (one per category). */
    val defaultTemplates: List<QuestTemplate> = listOf(
        QuestTemplate("Push-ups / Bodyweight Training", QuestCategory.PHYSICAL, 50, "reps", StatType.STR),
        QuestTemplate("Deep Focus Study / Skill Building", QuestCategory.MENTAL, 90, "mins", StatType.INT),
        QuestTemplate("Core Conditioning", QuestCategory.CONDITIONING, 20, "mins", StatType.VIT),
        QuestTemplate("Daily Planning & Review", QuestCategory.DISCIPLINE, 1, "task", StatType.PER)
    )

    /** Pool used by the System Quest Generator, grouped by category. */
    val templatePool: Map<QuestCategory, List<QuestTemplate>> = mapOf(
        QuestCategory.PHYSICAL to listOf(
            defaultTemplates[0],
            QuestTemplate("Bodyweight Squats", QuestCategory.PHYSICAL, 60, "reps", StatType.STR),
            QuestTemplate("Pull-ups / Inverted Rows", QuestCategory.PHYSICAL, 20, "reps", StatType.STR),
            QuestTemplate("Run / Brisk Walk", QuestCategory.PHYSICAL, 3, "km", StatType.AGI)
        ),
        QuestCategory.MENTAL to listOf(
            defaultTemplates[1],
            QuestTemplate("Read Non-Fiction", QuestCategory.MENTAL, 30, "pages", StatType.INT),
            QuestTemplate("Technical Skill Practice", QuestCategory.MENTAL, 60, "mins", StatType.INT)
        ),
        QuestCategory.CONDITIONING to listOf(
            defaultTemplates[2],
            QuestTemplate("Mobility & Stretching", QuestCategory.CONDITIONING, 15, "mins", StatType.AGI),
            QuestTemplate("Cardio Intervals", QuestCategory.CONDITIONING, 20, "mins", StatType.VIT)
        ),
        QuestCategory.DISCIPLINE to listOf(
            defaultTemplates[3],
            QuestTemplate("Journal Entry", QuestCategory.DISCIPLINE, 1, "entry", StatType.PER),
            QuestTemplate("No-Social-Media Block", QuestCategory.DISCIPLINE, 60, "mins", StatType.PER),
            QuestTemplate("Hydration Protocol", QuestCategory.DISCIPLINE, 8, "glasses", StatType.VIT, scales = false)
        )
    )

    fun penaltyPool(): List<PenaltyTask> = listOf(
        PenaltyTask(
            title = "Penalty Workout",
            description = "50 Burpees or 3-Minute Plank Hold",
            type = PenaltyType.REPS,
            target = 50,
            unit = "burpees"
        ),
        PenaltyTask(
            title = "Survival Zone",
            description = "45 Minutes Zero-Phone Deep Focus",
            type = PenaltyType.TIMER,
            target = 45,
            unit = "min"
        ),
        PenaltyTask(
            title = "Cold Reset",
            description = "Cold Shower + 100 Bodyweight Squats",
            type = PenaltyType.REPS,
            target = 100,
            unit = "squats"
        )
    )
}
