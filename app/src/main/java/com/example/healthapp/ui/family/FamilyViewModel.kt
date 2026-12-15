package com.example.healthapp.ui.family

import com.example.healthapp.data.MorningCard
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.healthapp.data.Appointment
import com.example.healthapp.data.DoseSlot
import com.example.healthapp.data.ElderProfile
import com.example.healthapp.data.LocalStore
import com.example.healthapp.data.Medication
import com.example.healthapp.data.Member
import com.example.healthapp.data.Repo
import com.example.healthapp.data.buildSlots
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/** 家人要改的長輩畫面設定（null = 不改） */
data class ElderDisplay(
    val fontScale: Float? = null,
    val showAppointments: Boolean? = null,
    val showHealth: Boolean? = null,
    val showHelpLines: Boolean? = null,
)

data class FamilyUi(
    val loaded: Boolean = false,
    val profile: ElderProfile = ElderProfile(),
    val meds: List<Medication> = emptyList(),
    val slots: List<DoseSlot> = emptyList(),
    val members: List<Member> = emptyList(),
    val appointments: List<Appointment> = emptyList(),
    val latestCard: MorningCard? = null,
    val now: LocalDateTime = LocalDateTime.now(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class FamilyViewModel(app: Application, val elderId: String) : AndroidViewModel(app) {
    private val store = LocalStore(app)
    val myName: String get() = store.myName

    private val clock = flow {
        while (true) {
            emit(LocalDateTime.now())
            delay(20_000)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LocalDateTime.now())

    private val meds = Repo.medsFlow(elderId).stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val todayLogs = clock.map { it.toLocalDate().toString() }.distinctUntilChanged()
        .flatMapLatest { Repo.logsFlow(elderId, it) }

    val ui: StateFlow<FamilyUi> = combine(
        Repo.profileFlow(elderId), meds, todayLogs, Repo.membersFlow(elderId), clock,
    ) { profile, medList, logs, members, now ->
        val list = medList.orEmpty()
        FamilyUi(
            loaded = medList != null,
            profile = profile,
            meds = list,
            slots = buildSlots(list, logs, now.toLocalTime()),
            members = members,
            now = now,
        )
    }.combine(Repo.appointmentsFlow(elderId)) { u, appts -> u.copy(appointments = appts) }
    .combine(Repo.cardsFlow(elderId)) { u, cards -> u.copy(latestCard = cards.firstOrNull()) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FamilyUi())

    fun saveMedication(med: Medication) = viewModelScope.launch { Repo.saveMedication(elderId, med) }
    fun deleteMedication(id: String) = viewModelScope.launch { Repo.deleteMedication(elderId, id) }
    fun saveAppointment(a: Appointment) = viewModelScope.launch { Repo.saveAppointment(elderId, a) }
    fun deleteAppointment(id: String) = viewModelScope.launch { Repo.deleteAppointment(elderId, id) }
    fun setElderDisplay(display: ElderDisplay) =
        viewModelScope.launch { Repo.setElderDisplay(elderId, display.fontScale, display.showAppointments, display.showHealth, display.showHelpLines) }
    fun setElderName(name: String) = viewModelScope.launch { Repo.setElderName(elderId, name) }
    fun likeCard(card: MorningCard) = viewModelScope.launch {
        runCatching { Repo.likeCard(elderId, card.id, myName.ifBlank { "家人" }) }
    }
    fun sendCheer(sticker: String, message: String) = viewModelScope.launch {
        Repo.sendCheer(elderId, myName.ifBlank { "家人" }, sticker, message)
    }
}
