package com.example.healthapp

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.healthapp.data.LocalStore
import com.example.healthapp.data.Repo
import com.example.healthapp.data.UserRole
import com.example.healthapp.reminder.ReminderScheduler
import com.example.healthapp.reminder.SyncWorker
import com.google.firebase.auth.FirebaseAuthException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

sealed interface Route {
    data object Loading : Route
    data object Welcome : Route
    data class ElderPairing(val elderId: String) : Route
    data class ElderHome(val elderId: String) : Route
    data object FamilyPairing : Route
    data class FamilyHome(val elderId: String) : Route
    data class Error(val message: String) : Route
}

/** 決定 App 打開要進哪個畫面（身分、是否已配對） */
class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val store = LocalStore(app)

    private val _route = MutableStateFlow<Route>(Route.Loading)
    val route: StateFlow<Route> = _route

    private val _fontScale = MutableStateFlow(store.fontScale)
    val fontScale: StateFlow<Float> = _fontScale

    init {
        start()
    }

    fun start() = viewModelScope.launch {
        _route.value = Route.Loading
        try {
            withTimeout(20_000) { Repo.ensureSignedIn() }
            _route.value = routeFromStore()
            if (store.role != null) SyncWorker.schedule(getApplication())
        } catch (e: Exception) {
            _route.value = Route.Error(friendly(e))
        }
    }

    private fun routeFromStore(): Route {
        val elderId = store.elderId
        return when (store.role) {
            UserRole.ELDER -> {
                val id = elderId ?: Repo.uid ?: return Route.Welcome
                if (store.elderPairingDone) Route.ElderHome(id) else Route.ElderPairing(id)
            }
            UserRole.FAMILY -> if (elderId != null) Route.FamilyHome(elderId) else Route.FamilyPairing
            null -> Route.Welcome
        }
    }

    fun chooseElder() = viewModelScope.launch {
        _route.value = Route.Loading
        try {
            val id = Repo.setupElder()
            store.role = UserRole.ELDER
            store.elderId = id
            SyncWorker.schedule(getApplication())
            _route.value = Route.ElderPairing(id)
        } catch (e: Exception) {
            _route.value = Route.Error(friendly(e))
        }
    }

    fun chooseFamily() {
        _route.value = Route.FamilyPairing
    }

    fun backToWelcome() {
        _route.value = Route.Welcome
    }

    fun elderPairingFinished() {
        store.elderPairingDone = true
        store.elderId?.let { _route.value = Route.ElderHome(it) }
    }

    fun showElderPairing() {
        store.elderId?.let { _route.value = Route.ElderPairing(it) }
    }

    fun familyJoined(elderId: String, myName: String) {
        store.role = UserRole.FAMILY
        store.elderId = elderId
        store.myName = myName
        SyncWorker.schedule(getApplication())
        _route.value = Route.FamilyHome(elderId)
    }

    fun setFontScale(scale: Float) {
        store.fontScale = scale
        _fontScale.value = scale
    }

    /** 切換身分：清掉這支手機的設定（雲端資料保留） */
    fun resetRole() {
        val app = getApplication<Application>()
        ReminderScheduler.cancelAll(app)
        SyncWorker.cancel(app)
        store.clear()
        _fontScale.value = 1f
        _route.value = Route.Welcome
    }

    private fun friendly(e: Exception): String {
        val msg = e.message.orEmpty()
        return when {
            e is FirebaseAuthException && (msg.contains("ADMIN_ONLY") || msg.contains("OPERATION_NOT_ALLOWED") || msg.contains("disabled")) ->
                "Firebase 尚未開啟「匿名登入」。\n請到 Firebase Console > Authentication > Sign-in method 啟用 Anonymous。"
            msg.contains("PERMISSION_DENIED") ->
                "雲端資料庫拒絕存取。\n請確認已依照 README 貼上 Firestore 安全規則。"
            else -> "連不上網路，請確認網路後再試一次。\n（$msg）"
        }
    }
}
