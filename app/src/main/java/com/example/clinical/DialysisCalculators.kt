package com.example.clinical

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ln
import kotlin.math.roundToInt

enum class AdequacyGrade(val label: String) {
    OPTIMAL("مثالي (يتجاوز معيار KDOQI)"),
    ADEQUATE("كافٍ (يحقق KDOQI ≥ 1.2)"),
    SUBOPTIMAL("دون المستوى المطلوب (أقل من KDOQI)"),
    INVALID("أدخل قيم يوريا الدم قبل وبعد الجلسة")
}

data class DialysisQualityResult(
    val urrPercent: Double,
    val spKtv: Double,
    val grade: AdequacyGrade,
    val recommendation: String
)

enum class UfrRisk(val label: String) {
    SAFE("معدل سحب آمن (≤ 10 مل/كغ/ساعة)"),
    CAUTION("معدل سحب متوسط (10–13 مل/كغ/ساعة)"),
    HIGH_RISK("معدل سحب مرتفع (> 13 مل/كغ/ساعة)")
}

data class UltrafiltrationPlanResult(
    val interdialyticGainKg: Double,
    val totalUfGoalMl: Int,
    val ufRateMlKgHr: Double,
    val risk: UfrRisk,
    val guidance: String
)

data class MineralBoneResult(
    val correctedCalciumMgDl: Double,
    val caPhosphorusProduct: Double,
    val productWithinTarget: Boolean,
    val guidance: String
)

object DialysisCalculators {

    fun calculateDaugirdasKtv(
        preBunMgDl: Double,
        postBunMgDl: Double,
        durationMinutes: Double,
        ufVolumeMl: Double,
        postWeightKg: Double
    ): DialysisQualityResult {
        if (preBunMgDl <= 0.0 || postBunMgDl < 0.0 || postBunMgDl >= preBunMgDl ||
            durationMinutes <= 0.0 || postWeightKg <= 0.0
        ) {
            return DialysisQualityResult(
                urrPercent = 0.0,
                spKtv = 0.0,
                grade = AdequacyGrade.INVALID,
                recommendation = "يجب أن تكون قيمة اليوريا قبل الجلسة أعلى من بعدها مع مدة ووزن صحيحين."
            )
        }

        val ratio = postBunMgDl / preBunMgDl
        val urr = ((1.0 - ratio) * 100.0).coerceIn(0.0, 100.0)
        val tHours = durationMinutes / 60.0
        val ufLiters = (ufVolumeMl / 1000.0).coerceAtLeast(0.0)
        val innerArg = ratio - (0.008 * tHours)

        if (innerArg <= 0.01) {
            return DialysisQualityResult(
                urrPercent = round2(urr),
                spKtv = 0.0,
                grade = AdequacyGrade.INVALID,
                recommendation = "نسبة اليوريا بعد/قبل الجلسة منخفضة جداً بالنسبة للمدة؛ يرجى التحقق من نتائج المختبر."
            )
        }

        val spKtv = (-ln(innerArg) + (4.0 - 3.5 * ratio) * (ufLiters / postWeightKg)).coerceIn(0.0, 5.0)
        val roundedUrr = round2(urr)
        val roundedKtv = round2(spKtv)

        val (grade, rec) = when {
            roundedKtv >= 1.4 && roundedUrr >= 70.0 -> AdequacyGrade.OPTIMAL to
                "الكفاءة تتجاوز الحد الأدنى لإرشادات KDOQI (spKt/V ≥ 1.2 و URR ≥ 65%). استمر على الوصفة الحالية."
            roundedKtv >= 1.2 && roundedUrr >= 65.0 -> AdequacyGrade.ADEQUATE to
                "يحقق هدف KDOQI للغسيل ثلاث مرات أسبوعياً. تابع فحص كفاءة الوصلة الوعائية."
            else -> AdequacyGrade.SUBOPTIMAL to
                "أقل من هدف KDOQI (spKt/V < 1.2 أو URR < 65%). راجع معدل تدفق الدم (Qb)، حجم المصفاة، مدة الجلسة، أو إعادة التدوير."
        }

        return DialysisQualityResult(
            urrPercent = roundedUrr,
            spKtv = roundedKtv,
            grade = grade,
            recommendation = rec
        )
    }

    fun calculateUltrafiltrationPlan(
        preWeightKg: Double,
        dryWeightKg: Double,
        salinePrimeAndRinseMl: Double,
        oralIntakeMl: Double,
        durationHours: Double
    ): UltrafiltrationPlanResult {
        if (preWeightKg <= 0.0 || dryWeightKg <= 0.0 || durationHours <= 0.0) {
            return UltrafiltrationPlanResult(0.0, 0, 0.0, UfrRisk.SAFE, "أدخل قيماً صحيحة للوزن والمدة.")
        }
        val gainKg = (preWeightKg - dryWeightKg).coerceAtLeast(0.0)
        val totalMl = (gainKg * 1000.0 + salinePrimeAndRinseMl.coerceAtLeast(0.0) + oralIntakeMl.coerceAtLeast(0.0))
            .roundToInt()
            .coerceIn(0, 8000)
        val ufr = totalMl / (preWeightKg * durationHours)
        val roundedUfr = round2(ufr)

        val (risk, msg) = when {
            roundedUfr > 13.0 -> UfrRisk.HIGH_RISK to
                "معدل السحب يتجاوز 13 مل/كغ/ساعة. خطر مرتفع لهبوط الضغط أثناء الغسيل؛ يُنصح بتمديد مدة الجلسة أو تجزئة السحب."
            roundedUfr > 10.0 -> UfrRisk.CAUTION to
                "معدل السحب بين 10–13 مل/كغ/ساعة. راقب ضغط الدم كل 15–30 دقيقة وتابع الأعراض."
            else -> UfrRisk.SAFE to
                "معدل السحب ضمن الحد الآمن الموصى به (≤ 10 مل/كغ/ساعة)."
        }

        return UltrafiltrationPlanResult(
            interdialyticGainKg = round2(gainKg),
            totalUfGoalMl = totalMl,
            ufRateMlKgHr = roundedUfr,
            risk = risk,
            guidance = msg
        )
    }

    fun calculateMineralBone(
        measuredCalciumMgDl: Double,
        albuminGdL: Double,
        phosphorusMgDl: Double
    ): MineralBoneResult {
        val correctedCa = round2(measuredCalciumMgDl + 0.8 * (4.0 - albuminGdL))
        val product = round2(correctedCa * phosphorusMgDl)
        val ok = product < 55.0
        val msg = if (ok) {
            "حاصل ضرب الكالسيوم × الفوسفور أقل من حد KDOQI البالغ 55 ملغ²/ديسيلتر²."
        } else {
            "حاصل Ca × P ≥ 55 ملغ²/ديسيلتر². خطر مرتفع لتكلس الأوعية؛ راجع رابطات الفوسفور ونظائر فيتامين د."
        }
        return MineralBoneResult(
            correctedCalciumMgDl = correctedCa,
            caPhosphorusProduct = product,
            productWithinTarget = ok,
            guidance = msg
        )
    }

    fun calculateMap(systolic: Long, diastolic: Long): Int {
        if (systolic <= 0 || diastolic <= 0) return 0
        return ((systolic + 2.0 * diastolic) / 3.0).roundToInt()
    }

    fun isIntradialyticHypotension(preSbp: Long, postSbp: Long): Boolean {
        if (preSbp <= 0 || postSbp <= 0) return false
        return postSbp < 90L || (preSbp - postSbp) >= 20L
    }

    fun todayIsoDate(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(Date())
    }

    fun nowDateTimeString(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        return fmt.format(Date())
    }

    fun shiftIsoDate(isoDate: String, daysDelta: Int): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val parsed = runCatching { fmt.parse(isoDate) }.getOrNull() ?: Date()
        val cal = Calendar.getInstance().apply {
            time = parsed
            add(Calendar.DAY_OF_YEAR, daysDelta)
        }
        return fmt.format(cal.time)
    }

    fun formatDisplayDate(isoDate: String): String {
        val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val outFmt = SimpleDateFormat("EEEE، d MMMM yyyy", Locale("ar"))
        val date = runCatching { inFmt.parse(isoDate) }.getOrNull() ?: return isoDate
        return outFmt.format(date)
    }

    private fun round2(value: Double): Double = (value * 100.0).roundToInt() / 100.0
}
