package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.clinical.AdequacyGrade
import com.example.clinical.DialysisCalculators
import com.example.clinical.UfrRisk
import com.example.model.AccessCondition
import com.example.model.DialysisSession
import com.example.model.Patient
import com.example.model.SessionStatus
import com.example.model.ShiftTime
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.AmberCautionContainer
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralAlertContainer
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.EmeraldOkContainer
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleSessionDialog(
    patients: List<Patient>,
    defaultDate: String,
    existingSession: DialysisSession? = null,
    preselectedPatient: Patient? = null,
    onDismiss: () -> Unit,
    onSave: (DialysisSession) -> Unit
) {
    val initialPatient = existingSession?.let { s -> patients.firstOrNull { it.id == s.patientId } }
        ?: preselectedPatient
        ?: patients.firstOrNull()

    var selectedPatient by remember { mutableStateOf(initialPatient) }
    var patientMenuExpanded by remember { mutableStateOf(false) }
    var scheduledDate by remember { mutableStateOf(existingSession?.scheduledDate ?: defaultDate) }
    var shiftTime by remember { mutableStateOf(existingSession?.shiftTime ?: initialPatient?.shiftTime ?: "Morning") }
    var stationBed by remember { mutableStateOf(existingSession?.stationBed ?: initialPatient?.stationBed ?: "سرير 1") }
    var durationText by remember { mutableStateOf((existingSession?.durationMin ?: initialPatient?.targetDurationMin ?: 240L).toString()) }
    var qbText by remember { mutableStateOf((existingSession?.bloodFlowMlMin ?: initialPatient?.bloodFlowMlMin ?: 350L).toString()) }
    var status by remember { mutableStateOf(existingSession?.status ?: "SCHEDULED") }
    var notes by remember { mutableStateOf(existingSession?.clinicalNotes ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingSession == null) "جدولة جلسة غسيل كلوي" else "تحديث جدول الجلسة") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (existingSession == null) {
                    ExposedDropdownMenuBox(
                        expanded = patientMenuExpanded,
                        onExpandedChange = { patientMenuExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedPatient?.let { "${it.fullName} (${it.mrn})" } ?: "اختر المريض",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("المريض") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = patientMenuExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = patientMenuExpanded,
                            onDismissRequest = { patientMenuExpanded = false }
                        ) {
                            patients.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text("${p.fullName} · ${p.mrn}") },
                                    onClick = {
                                        selectedPatient = p
                                        shiftTime = p.shiftTime
                                        stationBed = p.stationBed.ifBlank { "سرير 1" }
                                        durationText = p.targetDurationMin.toString()
                                        qbText = p.bloodFlowMlMin.toString()
                                        patientMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "المريض: ${existingSession.patientName}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                OutlinedTextField(
                    value = scheduledDate,
                    onValueChange = { scheduledDate = it },
                    label = { Text("التاريخ (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("الوردية", style = MaterialTheme.typography.labelLarge)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    ShiftTime.entries.forEach { s ->
                        FilterChip(
                            selected = shiftTime == s.code,
                            onClick = { shiftTime = s.code },
                            label = { Text(s.label) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stationBed,
                        onValueChange = { stationBed = it },
                        label = { Text("السرير / المحطة") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("المدة (دقيقة)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = qbText,
                    onValueChange = { qbText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("تدفق الدم المستهدف Qb (مل/دقيقة)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (existingSession != null && existingSession.status != "COMPLETED") {
                    Text("الحالة", style = MaterialTheme.typography.labelLarge)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        listOf("SCHEDULED", "IN_PROGRESS", "MISSED").forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(SessionStatus.fromRaw(st).label) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات الجدول / الملاحظات السريرية") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                if (error != null) {
                    Text(error ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = selectedPatient
                    if (existingSession == null && p == null) {
                        error = "يرجى تسجيل مريض أولاً."
                        return@Button
                    }
                    if (!Regex("""\d{4}-\d{2}-\d{2}""").matches(scheduledDate.trim())) {
                        error = "أدخل التاريخ بصيغة YYYY-MM-DD."
                        return@Button
                    }
                    val duration = (durationText.toLongOrNull() ?: 240L).coerceIn(60L, 600L)
                    val qb = (qbText.toLongOrNull() ?: 350L).coerceIn(100L, 600L)
                    val model = if (existingSession != null) {
                        existingSession.copy(
                            scheduledDate = scheduledDate.trim(),
                            shiftTime = shiftTime,
                            stationBed = stationBed.trim(),
                            durationMin = duration,
                            bloodFlowMlMin = qb,
                            status = status,
                            clinicalNotes = notes.trim()
                        )
                    } else {
                        DialysisSession(
                            patientId = p!!.id,
                            patientName = p.fullName,
                            stationBed = stationBed.trim().ifBlank { p.stationBed },
                            scheduledDate = scheduledDate.trim(),
                            shiftTime = shiftTime,
                            status = "SCHEDULED",
                            dryWeightKg = p.dryWeightKg,
                            durationMin = duration,
                            bloodFlowMlMin = qb,
                            clinicalNotes = notes.trim()
                        )
                    }
                    onSave(model)
                },
                modifier = Modifier.testTag("save_session_button")
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun StartSessionDialog(
    session: DialysisSession,
    patientDryWeightKg: Double,
    onDismiss: () -> Unit,
    onStart: (DialysisSession) -> Unit
) {
    val dryWeight = if (patientDryWeightKg > 0.0) patientDryWeightKg else session.dryWeightKg.takeIf { it > 0.0 } ?: 70.0
    var preWeightText by remember { mutableStateOf(if (session.preWeightKg > 0) session.preWeightKg.toString() else (dryWeight + 2.0).toString()) }
    var preSbpText by remember { mutableStateOf(if (session.preBpSystolic > 0) session.preBpSystolic.toString() else "138") }
    var preDbpText by remember { mutableStateOf(if (session.preBpDiastolic > 0) session.preBpDiastolic.toString() else "82") }
    var hrText by remember { mutableStateOf(if (session.heartRateBpm > 0) session.heartRateBpm.toString() else "76") }
    var tempText by remember { mutableStateOf(session.tempCelsius.toString()) }
    var rinseText by remember { mutableStateOf("200") }
    var accessCond by remember { mutableStateOf(session.accessCondition) }

    val preWt = preWeightText.toDoubleOrNull() ?: dryWeight
    val rinse = rinseText.toDoubleOrNull() ?: 0.0
    val ufPlan = DialysisCalculators.calculateUltrafiltrationPlan(
        preWeightKg = preWt,
        dryWeightKg = dryWeight,
        salinePrimeAndRinseMl = rinse,
        oralIntakeMl = 0.0,
        durationHours = (session.durationMin.coerceAtLeast(60L) / 60.0)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("بدء الجلسة · ${session.patientName}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "الوزن الجاف: $dryWeight كغ · المدة: ${session.durationMin} دقيقة",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = preWeightText,
                        onValueChange = { preWeightText = it },
                        label = { Text("الوزن قبل (كغ)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = rinseText,
                        onValueChange = { rinseText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("محلول الإرجاع (مل)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                val (bannerBg, bannerFg) = when (ufPlan.risk) {
                    UfrRisk.SAFE -> EmeraldOkContainer to EmeraldOk
                    UfrRisk.CAUTION -> AmberCautionContainer to AmberCaution
                    UfrRisk.HIGH_RISK -> CoralAlertContainer to CoralAlert
                }
                Surface(color = bannerBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "هدف السحب: ${ufPlan.totalUfGoalMl} مل · المعدل: ${ufPlan.ufRateMlKgHr} مل/كغ/س",
                            style = MaterialTheme.typography.labelMedium,
                            color = bannerFg,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(text = ufPlan.risk.label, style = MaterialTheme.typography.bodySmall, color = bannerFg)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = preSbpText,
                        onValueChange = { preSbpText = it.filter { c -> c.isDigit() } },
                        label = { Text("الضغط الانقباضي") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = preDbpText,
                        onValueChange = { preDbpText = it.filter { c -> c.isDigit() } },
                        label = { Text("الضغط الانبساطي") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hrText,
                        onValueChange = { hrText = it.filter { c -> c.isDigit() } },
                        label = { Text("النبض (نبضة/د)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tempText,
                        onValueChange = { tempText = it },
                        label = { Text("الحرارة (°م)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("فحص الوصلة الوعائية", style = MaterialTheme.typography.labelLarge)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AccessCondition.entries.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { cond ->
                                FilterChip(
                                    selected = accessCond == cond.code,
                                    onClick = { accessCond = cond.code },
                                    label = { Text(cond.label) }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val updated = session.copy(
                        status = "IN_PROGRESS",
                        preWeightKg = preWt.coerceIn(20.0, 300.0),
                        dryWeightKg = dryWeight.coerceIn(20.0, 300.0),
                        ufGoalMl = ufPlan.totalUfGoalMl.toLong().coerceIn(0L, 8000L),
                        preBpSystolic = (preSbpText.toLongOrNull() ?: 120L).coerceIn(40L, 300L),
                        preBpDiastolic = (preDbpText.toLongOrNull() ?: 80L).coerceIn(20L, 200L),
                        heartRateBpm = (hrText.toLongOrNull() ?: 75L).coerceIn(25L, 250L),
                        tempCelsius = (tempText.toDoubleOrNull() ?: 36.6).coerceIn(30.0, 43.0),
                        accessCondition = accessCond
                    )
                    onStart(updated)
                },
                modifier = Modifier.testTag("confirm_start_session_button")
            ) {
                Text("بدء العلاج")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun CompleteSessionDialog(
    session: DialysisSession,
    onDismiss: () -> Unit,
    onComplete: (DialysisSession) -> Unit
) {
    val defaultPostWt = if (session.postWeightKg > 0.0) session.postWeightKg else session.dryWeightKg.takeIf { it > 0.0 } ?: 70.0
    var postWeightText by remember { mutableStateOf(defaultPostWt.toString()) }
    var ufAchievedText by remember { mutableStateOf(if (session.ufAchievedMl > 0) session.ufAchievedMl.toString() else session.ufGoalMl.toString()) }
    var durationText by remember { mutableStateOf(session.durationMin.toString()) }
    var postSbpText by remember { mutableStateOf(if (session.postBpSystolic > 0) session.postBpSystolic.toString() else "124") }
    var postDbpText by remember { mutableStateOf(if (session.postBpDiastolic > 0) session.postBpDiastolic.toString() else "76") }
    var preBunText by remember { mutableStateOf(if (session.preBunMgDl > 0) session.preBunMgDl.toString() else "") }
    var postBunText by remember { mutableStateOf(if (session.postBunMgDl > 0) session.postBunMgDl.toString() else "") }
    var complications by remember { mutableStateOf(session.complications) }
    var notes by remember { mutableStateOf(session.clinicalNotes) }

    val postWt = postWeightText.toDoubleOrNull() ?: defaultPostWt
    val ufAch = ufAchievedText.toDoubleOrNull() ?: session.ufGoalMl.toDouble()
    val dur = durationText.toDoubleOrNull() ?: session.durationMin.toDouble()
    val preBun = preBunText.toDoubleOrNull() ?: 0.0
    val postBun = postBunText.toDoubleOrNull() ?: 0.0

    val quality = if (preBun > 0.0 && postBun > 0.0) {
        DialysisCalculators.calculateDaugirdasKtv(preBun, postBun, dur, ufAch, postWt)
    } else null

    val postSbp = postSbpText.toLongOrNull() ?: 120L
    val idhDetected = DialysisCalculators.isIntradialyticHypotension(session.preBpSystolic, postSbp)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إنهاء وتقييم الجلسة · ${session.patientName}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = postWeightText,
                        onValueChange = { postWeightText = it },
                        label = { Text("الوزن بعد (كغ)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = ufAchievedText,
                        onValueChange = { ufAchievedText = it.filter { c -> c.isDigit() } },
                        label = { Text("السحب الفعلي (مل)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter { c -> c.isDigit() } },
                        label = { Text("المدة الفعلية") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = postSbpText,
                        onValueChange = { postSbpText = it.filter { c -> c.isDigit() } },
                        label = { Text("انقباضي بعد") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = postDbpText,
                        onValueChange = { postDbpText = it.filter { c -> c.isDigit() } },
                        label = { Text("انبساطي بعد") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (idhDetected) {
                    Surface(color = CoralAlertContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "تنبيه هبوط ضغط أثناء الغسيل: انخفض الضغط الانقباضي ≥ 20 مم زئبق أو أقل من 90.",
                            color = CoralAlert,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Text("تحاليل كفاءة الغسيل الاختيارية (Daugirdas spKt/V و URR)", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = preBunText,
                        onValueChange = { preBunText = it },
                        label = { Text("يوريا قبل (ملغ/دل)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = postBunText,
                        onValueChange = { postBunText = it },
                        label = { Text("يوريا بعد (ملغ/دل)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (quality != null && quality.grade != AdequacyGrade.INVALID) {
                    val (qBg, qFg) = if (quality.grade == AdequacyGrade.SUBOPTIMAL) {
                        AmberCautionContainer to AmberCaution
                    } else {
                        EmeraldOkContainer to EmeraldOk
                    }
                    Surface(color = qBg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "spKt/V: ${quality.spKtv}  ·  URR: ${quality.urrPercent}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = qFg,
                                fontWeight = FontWeight.Bold
                            )
                            Text(text = quality.grade.label, style = MaterialTheme.typography.bodySmall, color = qFg)
                        }
                    }
                }

                OutlinedTextField(
                    value = complications,
                    onValueChange = { complications = it },
                    label = { Text("المضاعفات / الأعراض (مثل تشنجات، هبوط ضغط)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات ما بعد الجلسة") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val completed = session.copy(
                        status = "COMPLETED",
                        postWeightKg = postWt.coerceIn(20.0, 300.0),
                        ufAchievedMl = ufAch.roundToLong().coerceIn(0L, 8000L),
                        durationMin = dur.roundToLong().coerceIn(1L, 600L),
                        postBpSystolic = postSbp.coerceIn(40L, 300L),
                        postBpDiastolic = (postDbpText.toLongOrNull() ?: 76L).coerceIn(20L, 200L),
                        preBunMgDl = preBun.coerceIn(0.0, 300.0),
                        postBunMgDl = postBun.coerceIn(0.0, 300.0),
                        urrPercent = (quality?.urrPercent ?: 0.0).coerceIn(0.0, 100.0),
                        spKtv = (quality?.spKtv ?: 0.0).coerceIn(0.0, 5.0),
                        complications = complications.trim(),
                        clinicalNotes = notes.trim()
                    )
                    onComplete(completed)
                },
                modifier = Modifier.testTag("confirm_complete_session_button")
            ) {
                Text("إنهاء الجلسة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
