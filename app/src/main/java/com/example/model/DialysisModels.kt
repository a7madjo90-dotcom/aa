package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ClinicalStatus(val code: String, val label: String) {
    STABLE("STABLE", "مستقر"),
    WATCH("WATCH", "تحت المراقبة"),
    CRITICAL("CRITICAL", "حرج");

    companion object {
        fun fromRaw(raw: String): ClinicalStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: STABLE
    }
}

enum class AccessType(val code: String, val fullName: String) {
    AVF("AVF", "ناسور شرياني وريدي (AVF)"),
    AVG("AVG", "طعم شرياني وريدي (AVG)"),
    CVC("CVC", "قسطرة وريدية مركزية (CVC)");

    companion object {
        fun fromRaw(raw: String): AccessType =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: AVF
    }
}

enum class ShiftDays(val code: String, val label: String) {
    MWF("MWF", "إثنين / أربعاء / جمعة"),
    TTS("TTS", "ثلاثاء / خميس / سبت"),
    DAILY("Daily", "يومي / حاد"),
    CUSTOM("Custom", "مخصص");

    companion object {
        fun fromRaw(raw: String): ShiftDays =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: MWF
    }
}

enum class ShiftTime(val code: String, val label: String) {
    MORNING("Morning", "صباحي"),
    AFTERNOON("Afternoon", "مسائي"),
    EVENING("Evening", "ليلي");

    companion object {
        fun fromRaw(raw: String): ShiftTime =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: MORNING
    }
}

enum class SessionStatus(val code: String, val label: String) {
    SCHEDULED("SCHEDULED", "مجدولة"),
    IN_PROGRESS("IN_PROGRESS", "قيد التنفيذ"),
    COMPLETED("COMPLETED", "مكتملة"),
    MISSED("MISSED", "فائتة");

    companion object {
        fun fromRaw(raw: String): SessionStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: SCHEDULED
    }
}

enum class AccessCondition(val code: String, val label: String) {
    GOOD("GOOD", "ارتعاش ولغط جيد"),
    BRUISE("BRUISE", "ورم دموي / كدمة"),
    LOW_FLOW("LOW_FLOW", "تدفق منخفض / مقاومة"),
    INFECTED("INFECTED", "احمرار / علامة عدوى");

    companion object {
        fun fromRaw(raw: String): AccessCondition =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: GOOD
    }
}

enum class AlertLevel(val code: String, val label: String) {
    NORMAL("NORMAL", "طبيعي"),
    CAUTION("CAUTION", "تنبيه"),
    ALERT("ALERT", "خطر");

    companion object {
        fun fromRaw(raw: String): AlertLevel =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: NORMAL
    }
}

object ArabicClinicalLabels {
    fun sexLabel(code: String): String = when (code) {
        "M" -> "ذكر"
        "F" -> "أنثى"
        else -> "أخرى"
    }

    fun routeLabel(code: String): String = when (code) {
        "IV" -> "وريدي (IV)"
        "SC" -> "تحت الجلد (SC)"
        "PO" -> "فموي (PO)"
        "Dialyzer" -> "عبر المصفاة"
        else -> code
    }

    fun timingLabel(code: String): String = when (code) {
        "Pre-HD" -> "قبل الغسيل"
        "Intradialytic" -> "أثناء الغسيل"
        "Post-HD" -> "بعد الغسيل"
        "Home" -> "منزلي"
        else -> code
    }
}

@Keep
@IgnoreExtraProperties
data class Patient(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val mrn: String = "",
    val age: Long = 55L,
    val sex: String = "M",
    val dryWeightKg: Double = 70.0,
    val accessType: String = "AVF",
    val accessSite: String = "",
    val dialyzerType: String = "",
    val shiftDays: String = "MWF",
    val shiftTime: String = "Morning",
    val stationBed: String = "",
    val targetDurationMin: Long = 240L,
    val bloodFlowMlMin: Long = 350L,
    val dialysateFlowMlMin: Long = 500L,
    val heparinProtocol: String = "",
    val allergies: String = "",
    val clinicalStatus: String = "STABLE",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DialysisSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val patientId: String = "",
    val patientName: String = "",
    val stationBed: String = "",
    val scheduledDate: String = "",
    val shiftTime: String = "Morning",
    val status: String = "SCHEDULED",
    val preWeightKg: Double = 0.0,
    val postWeightKg: Double = 0.0,
    val dryWeightKg: Double = 0.0,
    val ufGoalMl: Long = 0L,
    val ufAchievedMl: Long = 0L,
    val durationMin: Long = 240L,
    val bloodFlowMlMin: Long = 350L,
    val preBpSystolic: Long = 0L,
    val preBpDiastolic: Long = 0L,
    val postBpSystolic: Long = 0L,
    val postBpDiastolic: Long = 0L,
    val heartRateBpm: Long = 0L,
    val tempCelsius: Double = 36.6,
    val preBunMgDl: Double = 0.0,
    val postBunMgDl: Double = 0.0,
    val urrPercent: Double = 0.0,
    val spKtv: Double = 0.0,
    val accessCondition: String = "GOOD",
    val complications: String = "",
    val clinicalNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MedicationOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val patientId: String = "",
    val patientName: String = "",
    val drugName: String = "",
    val dose: String = "",
    val route: String = "IV",
    val frequency: String = "كل جلسة غسيل",
    val timing: String = "Intradialytic",
    val active: Boolean = true,
    val lastAdministeredDate: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ConditionLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val patientId: String = "",
    val patientName: String = "",
    val recordedDate: String = "",
    val bpSystolic: Long = 120L,
    val bpDiastolic: Long = 80L,
    val heartRate: Long = 75L,
    val spo2Percent: Long = 98L,
    val weightKg: Double = 70.0,
    val hemoglobinGdl: Double = 0.0,
    val potassiumMeqL: Double = 0.0,
    val phosphorusMgDl: Double = 0.0,
    val alertLevel: String = "NORMAL",
    val symptoms: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
