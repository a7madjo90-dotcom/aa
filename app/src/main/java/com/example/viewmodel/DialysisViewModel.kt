package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.clinical.DialysisCalculators
import com.example.data.DialysisRepository
import com.example.model.ClinicalStatus
import com.example.model.ConditionLog
import com.example.model.DialysisSession
import com.example.model.MedicationOrder
import com.example.model.Patient
import com.example.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DialysisViewModel(
    private val repository: DialysisRepository,
    val currentUserId: String
) : ViewModel() {

    private fun <T> Flow<List<T>>.asUiStateFlow(label: String): StateFlow<UiState<List<T>>> =
        this.map<List<T>, UiState<List<T>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing $label", root)
                emit(UiState.Error(root.message ?: "تعذر تحميل $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val patientsState: StateFlow<UiState<List<Patient>>> =
        repository.observePatients(currentUserId)
            .map { list -> list.sortedBy { it.fullName.lowercase() } }
            .asUiStateFlow("المرضى")

    val sessionsState: StateFlow<UiState<List<DialysisSession>>> =
        repository.observeSessions(currentUserId)
            .map { list -> list.sortedWith(compareByDescending<DialysisSession> { it.scheduledDate }.thenBy { it.shiftTime }) }
            .asUiStateFlow("الجلسات")

    val medicationsState: StateFlow<UiState<List<MedicationOrder>>> =
        repository.observeMedications(currentUserId)
            .map { list -> list.sortedWith(compareByDescending<MedicationOrder> { it.active }.thenBy { it.patientName.lowercase() }) }
            .asUiStateFlow("الأدوية")

    val vitalsState: StateFlow<UiState<List<ConditionLog>>> =
        repository.observeConditionLogs(currentUserId)
            .map { list -> list.sortedByDescending { it.recordedDate } }
            .asUiStateFlow("العلامات الحيوية")

    private val _selectedDate = MutableStateFlow(DialysisCalculators.todayIsoDate())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    fun setSelectedDate(dateIso: String) {
        _selectedDate.value = dateIso
    }

    fun shiftSelectedDate(daysDelta: Int) {
        _selectedDate.value = DialysisCalculators.shiftIsoDate(_selectedDate.value, daysDelta)
    }

    fun resetToToday() {
        _selectedDate.value = DialysisCalculators.todayIsoDate()
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun savePatient(patient: Patient, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = if (patient.id.isBlank()) {
                repository.addPatient(patient).map { Unit }
            } else {
                repository.updatePatient(patient)
            }
            result.onSuccess {
                _feedbackMessage.value = if (patient.id.isBlank()) {
                    "تم تسجيل المريض ${patient.fullName}"
                } else {
                    "تم تحديث ملف ${patient.fullName}"
                }
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "تعذر حفظ بيانات المريض"
            }
        }
    }

    fun updatePatientStatus(patientId: String, status: String) {
        viewModelScope.launch {
            repository.updatePatientStatus(patientId, status)
                .onSuccess {
                    val label = ClinicalStatus.fromRaw(status).label
                    _feedbackMessage.value = "تم تحديث الحالة السريرية إلى: $label"
                }
                .onFailure { _feedbackMessage.value = it.message ?: "تعذر تحديث الحالة" }
        }
    }

    fun deletePatient(patientId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deletePatient(patientId)
                .onSuccess {
                    _feedbackMessage.value = "تم حذف ملف المريض"
                    onDeleted()
                }
                .onFailure { _feedbackMessage.value = it.message ?: "تعذر حذف المريض" }
        }
    }

    fun saveSession(session: DialysisSession, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = if (session.id.isBlank()) {
                repository.addSession(session).map { Unit }
            } else {
                repository.updateSession(session)
            }
            result.onSuccess {
                _feedbackMessage.value = when {
                    session.id.isBlank() -> "تمت جدولة جلسة للمريض ${session.patientName}"
                    session.status == "IN_PROGRESS" -> "بدأت الجلسة للمريض ${session.patientName}"
                    session.status == "COMPLETED" -> "اكتملت الجلسة للمريض ${session.patientName}"
                    else -> "تم تحديث جدول الجلسة"
                }
                onSuccess()
            }.onFailure { err ->
                _feedbackMessage.value = err.message ?: "تعذر حفظ الجلسة"
            }
        }
    }

    fun applyQualityToSession(
        session: DialysisSession,
        preBunMgDl: Double,
        postBunMgDl: Double,
        urrPercent: Double,
        spKtv: Double,
        noteAppend: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val combinedNotes = listOf(session.clinicalNotes, noteAppend)
                .filter { it.isNotBlank() }
                .joinToString(" | ")
                .take(500)
            val result = if (session.status == "COMPLETED") {
                repository.updateCompletedSessionQuality(
                    sessionId = session.id,
                    preBunMgDl = preBunMgDl,
                    postBunMgDl = postBunMgDl,
                    urrPercent = urrPercent,
                    spKtv = spKtv,
                    clinicalNotes = combinedNotes
                )
            } else {
                repository.updateSession(
                    session.copy(
                        preBunMgDl = preBunMgDl,
                        postBunMgDl = postBunMgDl,
                        urrPercent = urrPercent,
                        spKtv = spKtv,
                        clinicalNotes = combinedNotes
                    )
                )
            }
            result.onSuccess {
                _feedbackMessage.value = "تم حفظ spKt/V ($spKtv) و URR ($urrPercent%) لملف ${session.patientName}"
                onSuccess()
            }.onFailure {
                _feedbackMessage.value = it.message ?: "تعذر حفظ نتيجة الجودة"
            }
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            repository.deleteSession(sessionId)
                .onSuccess { _feedbackMessage.value = "تم حذف الجلسة" }
                .onFailure { _feedbackMessage.value = it.message ?: "تعذر حذف الجلسة" }
        }
    }

    fun saveMedication(order: MedicationOrder, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = if (order.id.isBlank()) {
                repository.addMedication(order).map { Unit }
            } else {
                repository.updateMedication(order)
            }
            result.onSuccess {
                _feedbackMessage.value = if (order.id.isBlank()) {
                    "تمت إضافة ${order.drugName} للمريض ${order.patientName}"
                } else {
                    "تم تحديث ${order.drugName}"
                }
                onSuccess()
            }.onFailure { _feedbackMessage.value = it.message ?: "تعذر حفظ الدواء" }
        }
    }

    fun toggleMedicationActive(medId: String, active: Boolean) {
        viewModelScope.launch {
            repository.toggleMedicationActive(medId, active)
                .onSuccess { _feedbackMessage.value = if (active) "تم تفعيل الدواء" else "تم إيقاف الدواء مؤقتاً" }
                .onFailure { _feedbackMessage.value = it.message ?: "تعذر تحديث حالة الدواء" }
        }
    }

    fun markMedicationGivenToday(medId: String) {
        viewModelScope.launch {
            val today = DialysisCalculators.todayIsoDate()
            repository.markMedicationGiven(medId, today)
                .onSuccess { _feedbackMessage.value = "تم توثيق إعطاء الجرعة اليوم ($today)" }
                .onFailure { _feedbackMessage.value = it.message ?: "تعذر توثيق الجرعة" }
        }
    }

    fun deleteMedication(medId: String) {
        viewModelScope.launch {
            repository.deleteMedication(medId)
                .onSuccess { _feedbackMessage.value = "تم حذف الوصفة الدوائية" }
                .onFailure { _feedbackMessage.value = it.message ?: "تعذر حذف الوصفة" }
        }
    }

    fun addConditionLog(log: ConditionLog, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.addConditionLog(log)
                .onSuccess {
                    _feedbackMessage.value = "تم تسجيل فحص الحالة للمريض ${log.patientName}"
                    onSuccess()
                }
                .onFailure { _feedbackMessage.value = it.message ?: "تعذر حفظ سجل الحالة" }
        }
    }

    fun deleteConditionLog(vitalId: String) {
        viewModelScope.launch {
            repository.deleteConditionLog(vitalId)
                .onSuccess { _feedbackMessage.value = "تم حذف سجل الحالة" }
                .onFailure { _feedbackMessage.value = it.message ?: "تعذر حذف السجل" }
        }
    }

    private companion object {
        const val TAG = "DialysisVM"
    }
}
