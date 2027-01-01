package com.example.healthapp.ui.elder

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.healthapp.data.Appointment
import com.example.healthapp.data.CardBackground
import com.example.healthapp.data.Cheer
import com.example.healthapp.data.MorningCard
import com.example.healthapp.data.DoseSlot
import com.example.healthapp.data.ElderProfile
import com.example.healthapp.data.LocalStore
import com.example.healthapp.data.Medication
import com.example.healthapp.data.Repo
import com.example.healthapp.data.buildSlots
import com.example.healthapp.data.expectedDoseCount
import com.example.healthapp.reminder.Notifications
import com.example.healthapp.reminder.ReminderScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

data class ElderUi(
    val loaded: Boolean = false,
    val profileLoaded: Boolean = false,
    val appointments: List<Appointment> = emptyList(),
    val profile: ElderProfile = ElderProfile(),
    val meds: List<Medication> = emptyList(),
    val slots: List<DoseSlot> = emptyList(),
    val newCheer: Cheer? = null,
    val earnedFlowers: Int = 0,
    val now: LocalDateTime = LocalDateTime.now(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class ElderViewModel(app: Application, private val elderId: String) : AndroidViewModel(app) {
    private val store = LocalStore(app)

    /** 每 20 秒更新一次「現在時間」，讓狀態（現在要吃／忘了吃）自動變化 */
    private val clock = flow {
        while (true) {
            emit(LocalDateTime.now())
            delay(20_000)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LocalDateTime.now())

    private val meds = Repo.medsFlow(elderId).stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val todayLogs = clock.map { it.toLocalDate().toString() }.distinctUntilChanged()
        .flatMapLatest { Repo.logsFlow(elderId, it) }

    private val lastCheerSeen = MutableStateFlow(store.lastCheerSeen)
    private val earned = MutableStateFlow(0)

    private val appointments = Repo.appointmentsFlow(elderId).stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val profile = Repo.profileFlow(elderId).stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val ui: StateFlow<ElderUi> = combine(
        profile, meds, todayLogs, Repo.cheersFlow(elderId), clock,
    ) { profile, medList, logs, cheers, now ->
        Triple(profile, medList, Triple(logs, cheers, now))
    }.combine(lastCheerSeen) { a, seen -> a to seen }
    .combine(appointments) { a, appts -> a to appts }
    .combine(earned) { (pair, appts), earnedNow ->
        val (first, seen) = pair
        val (profile, medList, rest) = first
        val (logs, cheers, now) = rest
        val list = medList.orEmpty()
        val newest = cheers.firstOrNull()?.takeIf { it.createdAt > seen && System.currentTimeMillis() - it.createdAt < 24 * 3600_000L }
        ElderUi(
            loaded = medList != null,
            profileLoaded = profile != null,
            appointments = appts.orEmpty(),
            profile = profile ?: ElderProfile(),
            meds = list,
            slots = buildSlots(list, logs, now.toLocalTime()),
            newCheer = newest,
            earnedFlowers = earnedNow,
            now = now,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ElderUi())

    init {
        // 家人改了藥品 → 長輩手機立刻重設鬧鐘
        viewModelScope.launch {
            meds.collect { list -> if (list != null) ReminderScheduler.sync(getApplication(), list) }
        }
        // 家人改了回診 → 重設回診提醒
        viewModelScope.launch {
            appointments.collect { list -> if (list != null) ReminderScheduler.syncAppointments(getApplication(), list) }
        }
    }

    fun checkIn(slot: DoseSlot) = viewModelScope.launch {
        val app = getApplication<Application>()
        Notifications.cancelMed(app, slot.time)
        ReminderScheduler.cancelFollowUp(app, slot.time)
        earned.value = 0
        earned.value = Repo.checkInSlot(
            elderId = elderId,
            date = LocalDate.now().toString(),
            time = slot.time,
            meds = slot.meds.filter { it.id !in slot.takenMedIds }.map { it.id to it.name },
            expectedDoses = expectedDoseCount(ui.value.meds),
        )
    }

    fun saveCard(card: MorningCard, cost: Int) = viewModelScope.launch { runCatching { Repo.saveCard(elderId, card, cost) } }

    /** 看完獎勵廣告 → +1 朵花（每天上限在 Repo 用交易檢查） */
    fun rewardAd() = viewModelScope.launch {
        runCatching { kotlinx.coroutines.withTimeout(15_000) { Repo.rewardAdFlower(elderId, LocalDate.now().toString()) } }
            .onFailure { android.util.Log.w("ElderVM", "廣告獎勵寫入失敗", it) }
    }

    fun unlock(bg: CardBackground) = viewModelScope.launch { runCatching { Repo.unlockBackground(elderId, bg) } }

    fun setFontScale(scale: Float) = viewModelScope.launch { Repo.setElderDisplay(elderId, fontScale = scale) }

    fun dismissCheer(cheer: Cheer) {
        store.lastCheerSeen = cheer.createdAt
        lastCheerSeen.value = cheer.createdAt
    }
}
