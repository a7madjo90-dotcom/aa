package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.clinical.DialysisCalculators
import com.example.model.AccessType
import com.example.model.AlertLevel
import com.example.model.ArabicClinicalLabels
import com.example.model.ClinicalStatus
import com.example.model.ConditionLog
import com.example.model.MedicationOrder
import com.example.model.Patient
import com.example.model.ShiftDays
import com.example.model.ShiftTime

@Composable
fun PatientFormDialog(
    existing: Patient? = null,
    onDismiss: () -> Unit,
    onSave: (Patient) -> Unit
) {
    var fullName by remember { mutableStateOf(existing?.fullName ?: "") }
    var mrn by remember { mutableStateOf(existing?.mrn ?: "") }
    var ageText by remember { mutableStateOf((existing?.age ?: 58L).toString()) }
    var sex by remember { mutableStateOf(existing?.sex ?: "M") }
    var dryWeightText by remember { mutableStateOf((existing?.dryWeightKg ?: 70.0).toString()) }
    var accessType by remember { mutableStateOf(existing?.accessType ?: "AVF") }
    var accessSite by remember { mutableStateOf(existing?.accessSite ?: "الساعد الأيسر (AVF)") }
    var dialyzerType by remember { mutableStateOf(existing?.dialyzerType ?: "FX80 High-Flux") }
    var shiftDays by remember { mutableStateOf(existing?.shiftDays ?: "MWF") }
    var shiftTime by remember { mutableStateOf(existing?.shiftTime ?: "Morning") }
    var stationBed by remember { mutableStateOf(existing?.stationBed ?: "سرير 1") }
    var durationText by remember { mutableStateOf((existing?.targetDurationMin ?: 240L).toString()) }
    var qbText by remember { mutableStateOf((existing?.bloodFlowMlMin ?: 350L).toString()) }
    var qdText by remember { mutableStateOf((existing?.dialysateFlowMlMin ?: 500L).toString()) }
    var heparin by remember { mutableStateOf(existing?.heparinProtocol ?: "2000 وحدة جرعة بدء + 1000 وحدة/ساعة") }
    var allergies by remember { mutableStateOf(existing?.allergies ?: "لا توجد حساسية معروفة") }
    var status by remember { mutableStateOf(existing?.clinicalStatus ?: "STABLE") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "تسجيل مريض غسيل كلوي" else "تعديل ملف المريض") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("الاسم الكامل *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("patient_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = mrn,
                        onValueChange = { mrn = it },
                        label = { Text("رقم الملف الطبي (MRN) *") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f).testTag("patient_mrn_input")
                    )
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it.filter { c -> c.isDigit() } },
                        label = { Text("العمر") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }

                Text("الجنس", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("M", "F", "Other").forEach { option ->
                        FilterChip(
                            selected = sex == option,
                            onClick = { sex = option },
                            label = { Text(ArabicClinicalLabels.sexLabel(option)) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dryWeightText,
                        onValueChange = { dryWeightText = it },
                        label = { Text("الوزن الجاف (كغ) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stationBed,
                        onValueChange = { stationBed = it },
                        label = { Text("السرير / المحطة") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("نوع الوصلة الوعائية", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccessType.entries.forEach { a ->
                        FilterChip(
                            selected = accessType == a.code,
                            onClick = { accessType = a.code },
                            label = { Text(a.code) }
                        )
                    }
                }
                OutlinedTextField(
                    value = accessSite,
                    onValueChange = { accessSite = it },
                    label = { Text("موقع الوصلة (مثال: الساعد الأيسر)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("جدول الأيام والوردية", style = MaterialTheme.typography.labelLarge)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    ShiftDays.entries.forEach { sd ->
                        FilterChip(selected = shiftDays == sd.code, onClick = { shiftDays = sd.code }, label = { Text(sd.label) })
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    ShiftTime.entries.forEach { st ->
                        FilterChip(selected = shiftTime == st.code, onClick = { shiftTime = st.code }, label = { Text(st.label) })
                    }
                }

                OutlinedTextField(
                    value = dialyzerType,
                    onValueChange = { dialyzerType = it },
                    label = { Text("نوع المصفاة (Dialyzer)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter { c -> c.isDigit() } },
                        label = { Text("المدة (د)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = qbText,
                        onValueChange = { qbText = it.filter { c -> c.isDigit() } },
                        label = { Text("تدفق الدم Qb") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = qdText,
                        onValueChange = { qdText = it.filter { c -> c.isDigit() } },
                        label = { Text("تدفق السائل Qd") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = heparin,
                    onValueChange = { heparin = it },
                    label = { Text("بروتوكول الهيبارين / منع التخثر") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = allergies,
                    onValueChange = { allergies = it },
                    label = { Text("الحساسية الدوائية") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("الحالة السريرية", style = MaterialTheme.typography.labelLarge)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    ClinicalStatus.entries.forEach { cs ->
                        FilterChip(
                            selected = status == cs.code,
                            onClick = { status = cs.code },
                            label = { Text(cs.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات سريرية") },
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
                    val trimmedName = fullName.trim()
                    val trimmedMrn = mrn.trim()
                    val dryWt = dryWeightText.toDoubleOrNull()
                    if (trimmedName.isBlank()) {
                        error = "اسم المريض مطلوب."
                        return@Button
                    }
                    if (trimmedMrn.isBlank()) {
                        error = "رقم الملف الطبي (MRN) مطلوب."
                        return@Button
                    }
                    if (dryWt == null || dryWt !in 20.0..250.0) {
                        error = "يجب أن يكون الوزن الجاف بين 20 و 250 كغ."
                        return@Button
                    }
                    val patient = (existing ?: Patient()).copy(
                        fullName = trimmedName,
                        mrn = trimmedMrn,
                        age = (ageText.toLongOrNull() ?: 55L).coerceIn(1L, 120L),
                        sex = sex,
                        dryWeightKg = dryWt,
                        accessType = accessType,
                        accessSite = accessSite.trim(),
                        dialyzerType = dialyzerType.trim(),
                        shiftDays = shiftDays,
                        shiftTime = shiftTime,
                        stationBed = stationBed.trim(),
                        targetDurationMin = (durationText.toLongOrNull() ?: 240L).coerceIn(60L, 480L),
                        bloodFlowMlMin = (qbText.toLongOrNull() ?: 350L).coerceIn(100L, 600L),
                        dialysateFlowMlMin = (qdText.toLongOrNull() ?: 500L).coerceIn(300L, 800L),
                        heparinProtocol = heparin.trim(),
                        allergies = allergies.trim(),
                        clinicalStatus = status,
                        notes = notes.trim()
                    )
                    onSave(patient)
                },
                modifier = Modifier.testTag("save_patient_button")
            ) {
                Text("حفظ المريض")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicationFormDialog(
    patients: List<Patient>,
    preselectedPatient: Patient? = null,
    existing: MedicationOrder? = null,
    onDismiss: () -> Unit,
    onSave: (MedicationOrder) -> Unit
) {
    val initialPatient = existing?.let { m -> patients.firstOrNull { it.id == m.patientId } }
        ?: preselectedPatient
        ?: patients.firstOrNull()

    var selectedPatient by remember { mutableStateOf(initialPatient) }
    var patientExpanded by remember { mutableStateOf(false) }
    var drugName by remember { mutableStateOf(existing?.drugName ?: "") }
    var dose by remember { mutableStateOf(existing?.dose ?: "") }
    var route by remember { mutableStateOf(existing?.route ?: "IV") }
    var frequency by remember { mutableStateOf(existing?.frequency ?: "كل جلسة غسيل") }
    var timing by remember { mutableStateOf(existing?.timing ?: "Intradialytic") }
    var active by remember { mutableStateOf(existing?.active ?: true) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "إضافة وصفة دوائية" else "تعديل الوصفة الدوائية") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (existing == null && preselectedPatient == null) {
                    ExposedDropdownMenuBox(
                        expanded = patientExpanded,
                        onExpandedChange = { patientExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedPatient?.let { "${it.fullName} (${it.mrn})" } ?: "اختر المريض",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("المريض") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = patientExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = patientExpanded,
                            onDismissRequest = { patientExpanded = false }
                        ) {
                            patients.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text("${p.fullName} · ${p.mrn}") },
                                    onClick = {
                                        selectedPatient = p
                                        patientExpanded = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "المريض: ${existing?.patientName ?: selectedPatient?.fullName.orEmpty()}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (existing == null) {
                    Text("أدوية غسيل كلوي شائعة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        listOf(
                            Triple("إريثروبويتين ألفا", "4000 وحدة", "IV"),
                            Triple("حديد سكروز", "100 ملغ", "IV"),
                            Triple("كالسيتريول", "1 مكغ", "IV"),
                            Triple("سيفيلامير", "800 ملغ", "PO")
                        ).forEach { (presetDrug, presetDose, presetRoute) ->
                            AssistChip(
                                onClick = {
                                    drugName = presetDrug
                                    dose = presetDose
                                    route = presetRoute
                                    timing = if (presetRoute == "PO") "Home" else "Intradialytic"
                                },
                                label = { Text(presetDrug) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = drugName,
                    onValueChange = { drugName = it },
                    label = { Text("اسم الدواء *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("med_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dose,
                        onValueChange = { dose = it },
                        label = { Text("الجرعة *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("med_dose_input")
                    )
                    OutlinedTextField(
                        value = frequency,
                        onValueChange = { frequency = it },
                        label = { Text("التكرار *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("طريقة الإعطاء", style = MaterialTheme.typography.labelLarge)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    listOf("IV", "SC", "PO", "Dialyzer").forEach { r ->
                        FilterChip(
                            selected = route == r,
                            onClick = { route = r },
                            label = { Text(ArabicClinicalLabels.routeLabel(r)) }
                        )
                    }
                }

                Text("توقيت الإعطاء", style = MaterialTheme.typography.labelLarge)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    listOf("Pre-HD", "Intradialytic", "Post-HD", "Home").forEach { t ->
                        FilterChip(
                            selected = timing == t,
                            onClick = { timing = t },
                            label = { Text(ArabicClinicalLabels.timingLabel(t)) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("الوصفة نشطة", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = active, onCheckedChange = { active = it })
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("معايير الإيقاف / الملاحظات") },
                    maxLines = 2,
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
                    if (existing == null && p == null) {
                        error = "اختر مريضاً أولاً."
                        return@Button
                    }
                    if (drugName.isBlank() || dose.isBlank() || frequency.isBlank()) {
                        error = "اسم الدواء والجرعة والتكرار حقول مطلوبة."
                        return@Button
                    }
                    val order = (existing ?: MedicationOrder()).copy(
                        patientId = existing?.patientId ?: p!!.id,
                        patientName = existing?.patientName ?: p!!.fullName,
                        drugName = drugName.trim(),
                        dose = dose.trim(),
                        route = route,
                        frequency = frequency.trim(),
                        timing = timing,
                        active = active,
                        notes = notes.trim()
                    )
                    onSave(order)
                },
                modifier = Modifier.testTag("save_medication_button")
            ) {
                Text("حفظ الوصفة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun ConditionLogDialog(
    patient: Patient,
    onDismiss: () -> Unit,
    onSave: (ConditionLog) -> Unit
) {
    var recordedDate by remember { mutableStateOf(DialysisCalculators.nowDateTimeString()) }
    var sbpText by remember { mutableStateOf("132") }
    var dbpText by remember { mutableStateOf("80") }
    var hrText by remember { mutableStateOf("76") }
    var spo2Text by remember { mutableStateOf("98") }
    var weightText by remember { mutableStateOf(patient.dryWeightKg.toString()) }
    var hbText by remember { mutableStateOf("10.8") }
    var kText by remember { mutableStateOf("4.8") }
    var phosText by remember { mutableStateOf("4.9") }
    var symptoms by remember { mutableStateOf("") }

    val sbp = (sbpText.toLongOrNull() ?: 120L).coerceIn(40L, 300L)
    val spo2 = (spo2Text.toLongOrNull() ?: 98L).coerceIn(50L, 100L)
    val potassium = (kText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 12.0)

    val autoAlert = when {
        sbp < 90L || sbp >= 180L || spo2 < 92L || potassium >= 6.0 -> "ALERT"
        sbp < 100L || sbp >= 160L || potassium >= 5.5 -> "CAUTION"
        else -> "NORMAL"
    }
    var alertLevel by remember(autoAlert) { mutableStateOf(autoAlert) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تقييم الحالة والعلامات · ${patient.fullName}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = recordedDate,
                    onValueChange = { recordedDate = it },
                    label = { Text("الوقت والتاريخ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sbpText,
                        onValueChange = { sbpText = it.filter { c -> c.isDigit() } },
                        label = { Text("الانقباضي") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dbpText,
                        onValueChange = { dbpText = it.filter { c -> c.isDigit() } },
                        label = { Text("الانبساطي") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = hrText,
                        onValueChange = { hrText = it.filter { c -> c.isDigit() } },
                        label = { Text("النبض") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = spo2Text,
                        onValueChange = { spo2Text = it.filter { c -> c.isDigit() } },
                        label = { Text("تشبع الأكسجين (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it },
                        label = { Text("الوزن (كغ)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("تحاليل الكلى الاختيارية", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hbText,
                        onValueChange = { hbText = it },
                        label = { Text("الهيموغلوبين") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = kText,
                        onValueChange = { kText = it },
                        label = { Text("البوتاسيوم K⁺") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = phosText,
                        onValueChange = { phosText = it },
                        label = { Text("الفوسفور PO₄") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("مستوى التنبيه", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AlertLevel.entries.forEach { lvl ->
                        FilterChip(
                            selected = alertLevel == lvl.code,
                            onClick = { alertLevel = lvl.code },
                            label = { Text(lvl.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = symptoms,
                    onValueChange = { symptoms = it },
                    label = { Text("الأعراض / التقييم (مثال: وذمة، ضيق تنفس)") },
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
                    val weight = weightText.toDoubleOrNull()
                    if (weight == null || weight !in 20.0..300.0) {
                        error = "يجب أن يكون الوزن بين 20 و 300 كغ."
                        return@Button
                    }
                    onSave(
                        ConditionLog(
                            patientId = patient.id,
                            patientName = patient.fullName,
                            recordedDate = recordedDate.trim().ifBlank { DialysisCalculators.nowDateTimeString() },
                            bpSystolic = sbp,
                            bpDiastolic = (dbpText.toLongOrNull() ?: 80L).coerceIn(20L, 200L),
                            heartRate = (hrText.toLongOrNull() ?: 75L).coerceIn(25L, 250L),
                            spo2Percent = spo2,
                            weightKg = weight,
                            hemoglobinGdl = (hbText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 25.0),
                            potassiumMeqL = potassium,
                            phosphorusMgDl = (phosText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 20.0),
                            alertLevel = alertLevel,
                            symptoms = symptoms.trim()
                        )
                    )
                },
                modifier = Modifier.testTag("save_condition_log_button")
            ) {
                Text("حفظ العلامات")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
