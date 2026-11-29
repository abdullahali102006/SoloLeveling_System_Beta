package com.hunter.system

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hunter.system.data.DailyReward
import com.hunter.system.data.PenaltyTask
import com.hunter.system.data.Quest
import com.hunter.system.data.QuestCategory
import com.hunter.system.data.SaveData
import com.hunter.system.data.StatType
import com.hunter.system.data.SystemEngine
import com.hunter.system.data.SystemRepository
import com.hunter.system.system.NotificationHelper
import com.hunter.system.system.PenaltyCheckWorker
import com.hunter.system.system.SystemFeedback
import com.hunter.system.system.SystemScheduler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

sealed interface SystemEvent {
    data class Reward(val reward: DailyReward) : SystemEvent
    data class LevelUp(val level: Int, val points: Int) : SystemEvent
    data class PenaltyTriggered(val taskTitle: String) : SystemEvent
    data object PenaltyCleared : SystemEvent
    data class Message(val title: String, val body: String) : SystemEvent
}

class SystemViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SystemRepository(application)
    val feedback = SystemFeedback(application)

    /** Null until the first DataStore read completes. */
    val state: StateFlow<SaveData?> = repository.data
        .onEach {
            feedback.soundEnabled = it.settings.soundEnabled
            feedback.hapticsEnabled = it.settings.hapticsEnabled
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _now = MutableStateFlow(System.currentTimeMillis())
    val now: StateFlow<Long> = _now.asStateFlow()

    private val _events = MutableStateFlow<List<SystemEvent>>(emptyList())
    val events: StateFlow<List<SystemEvent>> = _events.asStateFlow()

    private var lastCheckedDate: LocalDate = LocalDate.MIN

    init {
        viewModelScope.launch {
            checkDay()
            while (true) {
                val current = System.currentTimeMillis()
                _now.value = current
                if (LocalDate.now() != lastCheckedDate) checkDay()
                delay(1000L - (current % 1000L))
            }
        }
    }

    // ------------------------------------------------------------ Day / penalty

    private suspend fun checkDay() {
        lastCheckedDate = LocalDate.now()
        var triggered = false
        var title: String? = null
        repository.update { save ->
            val result = SystemEngine.rollover(save, LocalDate.now())
            triggered = result.penaltyTriggered
            title = result.data.penalty.task?.title
            result.data
        }
        if (triggered) onPenaltyTriggered(title ?: "Penalty Quest")
    }

    fun refreshDay() {
        viewModelScope.launch { checkDay() }
    }

    private fun onPenaltyTriggered(title: String) {
        feedback.penaltyAlarm()
        NotificationHelper.showPenalty(getApplication(), title)
        pushEvent(SystemEvent.PenaltyTriggered(title))
    }

    // ------------------------------------------------------------ Events

    private fun pushEvent(event: SystemEvent) {
        _events.update { it + event }
    }

    fun dismissEvent() {
        _events.update { if (it.isEmpty()) it else it.drop(1) }
    }

    // ------------------------------------------------------------ Quests

    fun incrementQuest(id: String, amount: Int) = progressAction(id) { it.progress + amount }

    fun completeQuest(id: String) = progressAction(id) { it.target }

    private fun progressAction(id: String, newProgress: (Quest) -> Int) {
        viewModelScope.launch {
            var outcome: SystemEngine.ProgressOutcome? = null
            repository.update { save ->
                val o = SystemEngine.applyProgress(save, id, newProgress, LocalDate.now())
                outcome = o
                o.data
            }
            outcome?.let { handleOutcome(it) }
        }
    }

    private fun handleOutcome(outcome: SystemEngine.ProgressOutcome) {
        val reward = outcome.reward
        when {
            reward != null -> {
                feedback.dailyClear()
                pushEvent(SystemEvent.Reward(reward))
            }
            outcome.levelsGained > 0 -> {
                feedback.levelUp()
                pushEvent(
                    SystemEvent.LevelUp(
                        level = outcome.data.player.level,
                        points = outcome.levelsGained * SystemEngine.POINTS_PER_LEVEL
                    )
                )
            }
            outcome.questCompleted -> feedback.questComplete()
            else -> feedback.click()
        }
    }

    fun addQuest(title: String, target: Int, unit: String, stat: StatType, category: QuestCategory) {
        viewModelScope.launch {
            repository.update { save ->
                val quest = Quest(
                    title = title.trim(),
                    category = category,
                    baseTarget = target,
                    target = target,
                    unit = unit.trim().ifBlank { "reps" },
                    stat = stat,
                    scales = false,
                    isCustom = true
                )
                save.copy(quests = save.quests + quest)
            }
            feedback.click()
        }
    }

    fun editQuest(id: String, title: String, target: Int, unit: String, stat: StatType, category: QuestCategory) {
        viewModelScope.launch {
            var outcomeReward: DailyReward? = null
            repository.update { save ->
                val quests = save.quests.map { q ->
                    if (q.id != id) q else {
                        val newProgress = q.progress.coerceAtMost(target)
                        q.copy(
                            title = title.trim(),
                            target = target,
                            baseTarget = if (q.isCustom) target else q.baseTarget,
                            // A manual target edit freezes scaling for that quest.
                            scales = if (target != q.target) false else q.scales,
                            unit = unit.trim().ifBlank { q.unit },
                            stat = stat,
                            category = category,
                            progress = newProgress
                        )
                    }
                }
                val (checked, reward) = SystemEngine.checkDailyClear(save.copy(quests = quests), LocalDate.now())
                outcomeReward = reward
                checked
            }
            outcomeReward?.let {
                feedback.dailyClear()
                pushEvent(SystemEvent.Reward(it))
            } ?: feedback.click()
        }
    }

    fun deleteQuest(id: String) {
        viewModelScope.launch {
            var outcomeReward: DailyReward? = null
            repository.update { save ->
                val remaining = save.quests.filterNot { it.id == id }
                val (checked, reward) = SystemEngine.checkDailyClear(save.copy(quests = remaining), LocalDate.now())
                outcomeReward = reward
                checked
            }
            outcomeReward?.let {
                feedback.dailyClear()
                pushEvent(SystemEvent.Reward(it))
            } ?: feedback.click()
        }
    }

    /** Replaces the System-generated quests with a fresh balanced set; custom quests are kept. */
    fun generateQuests() {
        viewModelScope.launch {
            repository.update { save ->
                val custom = save.quests.filter { it.isCustom }
                save.copy(quests = SystemEngine.generateQuests(save.player.level) + custom)
            }
            feedback.statAllocated()
        }
    }

    // ------------------------------------------------------------ Stats

    fun allocateStat(type: StatType) {
        viewModelScope.launch {
            var allocated = false
            repository.update { save ->
                if (save.player.statPoints <= 0) save else {
                    allocated = true
                    save.copy(
                        player = save.player.copy(
                            statPoints = save.player.statPoints - 1,
                            stats = save.player.stats.plus(type, 1)
                        )
                    )
                }
            }
            if (allocated) feedback.statAllocated() else feedback.error()
        }
    }

    // ------------------------------------------------------------ Penalty Zone

    fun addPenaltyReps(amount: Int) {
        viewModelScope.launch {
            repository.update { SystemEngine.addPenaltyReps(it, amount) }
            feedback.click()
        }
    }

    fun startPenaltyTimer() {
        viewModelScope.launch {
            repository.update { SystemEngine.startPenaltyTimer(it, System.currentTimeMillis()) }
            feedback.penaltyAlarm()
        }
    }

    fun completePenalty() {
        viewModelScope.launch {
            var cleared = false
            repository.update { save ->
                val next = SystemEngine.clearPenalty(save, System.currentTimeMillis())
                if (next == null) save else {
                    cleared = true
                    next
                }
            }
            if (cleared) {
                feedback.levelUp()
                pushEvent(SystemEvent.PenaltyCleared)
            } else {
                feedback.error()
            }
        }
    }

    // ------------------------------------------------------------ Settings

    fun setHunterName(name: String) {
        viewModelScope.launch {
            repository.update { it.copy(player = it.player.copy(hunterName = name.trim().ifBlank { "Player 01" })) }
            feedback.click()
        }
    }

    fun setSound(enabled: Boolean) {
        viewModelScope.launch {
            repository.update { it.copy(settings = it.settings.copy(soundEnabled = enabled)) }
            feedback.soundEnabled = enabled
            feedback.click()
        }
    }

    fun setHaptics(enabled: Boolean) {
        viewModelScope.launch {
            repository.update { it.copy(settings = it.settings.copy(hapticsEnabled = enabled)) }
            feedback.hapticsEnabled = enabled
            feedback.click()
        }
    }

    fun setWarning(enabled: Boolean) {
        viewModelScope.launch {
            repository.update { it.copy(settings = it.settings.copy(warningEnabled = enabled)) }
            SystemScheduler.rescheduleWarning(getApplication(), enabled)
            feedback.click()
        }
    }

    fun savePenaltyTask(task: PenaltyTask) {
        viewModelScope.launch {
            repository.update { save ->
                val exists = save.penaltyPool.any { it.id == task.id }
                val pool = if (exists) save.penaltyPool.map { if (it.id == task.id) task else it }
                else save.penaltyPool + task
                save.copy(penaltyPool = pool)
            }
            feedback.click()
        }
    }

    fun deletePenaltyTask(id: String) {
        viewModelScope.launch {
            var blocked = false
            repository.update { save ->
                if (save.penaltyPool.size <= 1) {
                    blocked = true
                    save
                } else save.copy(penaltyPool = save.penaltyPool.filterNot { it.id == id })
            }
            if (blocked) {
                feedback.error()
                pushEvent(SystemEvent.Message("[SYSTEM]", "The Punishment Pool must contain at least one task."))
            } else feedback.click()
        }
    }

    // ------------------------------------------------------------ Backup

    fun exportJson(onResult: (String) -> Unit) {
        viewModelScope.launch {
            onResult(repository.exportJson())
            feedback.questComplete()
        }
    }

    fun importJson(raw: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val error = repository.importJson(raw)
            if (error == null) {
                checkDay()
                feedback.questComplete()
            } else {
                feedback.error()
            }
            onResult(error)
        }
    }

    fun resetPlayer() {
        viewModelScope.launch {
            repository.reset()
            _events.value = emptyList()
            feedback.penaltyAlarm()
            pushEvent(SystemEvent.Message("[SYSTEM RESET]", "Player data has been wiped. A new Hunter has awakened."))
        }
    }

    // ------------------------------------------------------------ Debug

    fun simulateMidnightFailure() {
        viewModelScope.launch {
            var triggered = false
            var title: String? = null
            repository.update { save ->
                val result = SystemEngine.simulateMidnightFailure(save, LocalDate.now())
                triggered = result.penaltyTriggered
                title = result.data.penalty.task?.title
                result.data
            }
            if (triggered) onPenaltyTriggered(title ?: "Penalty Quest")
        }
    }

    fun testWarningNotification() {
        viewModelScope.launch {
            val save = repository.current()
            val incomplete = save.quests.count { !it.isComplete }.coerceAtLeast(1)
            NotificationHelper.showWarning(getApplication(), incomplete)
            if (!NotificationHelper.canNotify(getApplication())) {
                pushEvent(
                    SystemEvent.Message(
                        "[NOTIFICATIONS BLOCKED]",
                        "Notification permission is off. Grant it in Settings so the System can warn you."
                    )
                )
            }
            feedback.click()
        }
    }

    /** Lets the worker share the same rollover code path for manual checks. */
    fun runBackgroundCheckNow() {
        viewModelScope.launch {
            val triggered = PenaltyCheckWorker.runPenaltyCheck(getApplication(), repository)
            if (triggered) {
                feedback.penaltyAlarm()
                pushEvent(SystemEvent.PenaltyTriggered(repository.current().penalty.task?.title ?: "Penalty Quest"))
            }
        }
    }
}
