package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.clinical.DialysisCalculators
import com.example.model.DialysisSession
import com.example.model.Patient
import com.example.model.ShiftTime
import com.example.model.UiState
import com.example.ui.components.ClinicalEmptyState
import com.example.ui.components.CompleteSessionDialog
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.KpiTile
import com.example.ui.components.MetricChip
import com.example.ui.components.PatientFormDialog
import com.example.ui.components.ScheduleSessionDialog
import com.example.ui.components.SessionStatusBadge
import com.example.ui.components.StartSessionDialog
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldOk
import com.example.viewmodel.DialysisViewModel

@Composable
fun ScheduleScreen(
    viewModel: DialysisViewModel,
    patientsState: UiState<List<Patient>>,
    sessionsState: UiState<List<DialysisSession>>,
    selectedDate: String,
    onOpenPatient: (String) -> Unit
) {
    var shiftFilter by remember { mutableStateOf("ALL") }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var editingSession by remember { mutableStateOf<DialysisSession?>(null) }
    var startingSession by remember { mutableStateOf<DialysisSession?>(null) }
    var completingSession by remember { mutableStateOf<DialysisSession?>(null) }
    var labScoringSession by remember { mutableStateOf<DialysisSession?>(null) }
    var deletingSession by remember { mutableStateOf<DialysisSession?>(null) }
    var showNewPatientDialog by remember { mutableStateOf(false) }

    val patients = (patientsState as? UiState.Success)?.data ?: emptyList()
    val patientMap = remember(patients) { patients.associateBy { it.id } }

    Box(modifier = Modifier.fillMaxSize()) {
        when (sessionsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    ClinicalEmptyState(
                        icon = Icons.Filled.CalendarMonth,
                        title = "تعذر تحميل الجدول",
                        description = sessionsState.message
                    )
                }
            }
            is UiState.Success -> {
                val allSessions = sessionsState.data
                val daySessions = allSessions.filter { it.scheduledDate == selectedDate }
                val filteredSessions = if (shiftFilter == "ALL") {
                    daySessions
                } else {
                    daySessions.filter { it.shiftTime.equals(shiftFilter, ignoreCase = true) }
                }

                val activeCount = daySessions.count { it.status == "IN_PROGRESS" }
                val scheduledCount = daySessions.count { it.status == "SCHEDULED" }
                val completedCount = daySessions.count { it.status == "COMPLETED" }
                val criticalCount = patients.count { it.clinicalStatus != "STABLE" }

                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .align(Alignment.TopCenter)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(
                                    onClick = { viewModel.shiftSelectedDate(-1) },
                                    modifier = Modifier.testTag("prev_day_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "اليوم السابق")
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = DialysisCalculators.formatDisplayDate(selectedDate),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val isToday = selectedDate == DialysisCalculators.todayIsoDate()
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = if (isToday) "جدول القسم لليوم" else selectedDate,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (!isToday) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "العودة لليوم",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.clickable { viewModel.resetToToday() }
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { viewModel.shiftSelectedDate(1) },
                                    modifier = Modifier.testTag("next_day_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "اليوم التالي")
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            KpiTile("نشطة", activeCount.toString(), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                            KpiTile("مجدولة", scheduledCount.toString(), MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                            KpiTile("مكتملة", completedCount.toString(), EmeraldOk, Modifier.weight(1f))
                            KpiTile(
                                "تنبيهات",
                                criticalCount.toString(),
                                if (criticalCount > 0) CoralAlert else AmberCaution,
                                Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = shiftFilter == "ALL",
                                onClick = { shiftFilter = "ALL" },
                                label = { Text("كل الورديات (${daySessions.size})") }
                            )
                            ShiftTime.entries.forEach { shift ->
                                val cnt = daySessions.count { it.shiftTime == shift.code }
                                FilterChip(
                                    selected = shiftFilter == shift.code,
                                    onClick = { shiftFilter = shift.code },
                                    label = { Text("${shift.label} ($cnt)") }
                                )
                            }
                        }
                    }

                    if (patients.isEmpty()) {
                        item {
                            ClinicalEmptyState(
                                icon = Icons.Filled.PersonAdd,
                                title = "لا يوجد مرضى مسجلون بعد",
                                description = "سجّل مرضى الغسيل الكلوي أولاً لجدولة الورديات والأسِرّة ومتابعة الأدوية وتسجيل الجلسات.",
                                actionLabel = "تسجيل أول مريض",
                                onAction = { showNewPatientDialog = true }
                            )
                        }
                    } else if (filteredSessions.isEmpty()) {
                        item {
                            ClinicalEmptyState(
                                icon = Icons.Filled.CalendarMonth,
                                title = "لا توجد جلسات مجدولة",
                                description = "أضف جلسة غسيل كلوي ليوم ${DialysisCalculators.formatDisplayDate(selectedDate)} لإدارة الأسِرّة والعلامات الحيوية.",
                                actionLabel = "جدولة جلسة",
                                onAction = { showScheduleDialog = true }
                            )
                        }
                    } else {
                        items(filteredSessions, key = { it.id }) { session ->
                            SessionCard(
                                session = session,
                                patient = patientMap[session.patientId],
                                onOpenPatient = { onOpenPatient(session.patientId) },
                                onStart = { startingSession = session },
                                onComplete = { completingSession = session },
                                onEditSchedule = { editingSession = session },
                                onScoreLabs = { labScoringSession = session },
                                onDelete = { deletingSession = session }
                            )
                        }
                    }
                }
            }
        }

        if (patients.isNotEmpty()) {
            FloatingActionButton(
                onClick = { showScheduleDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("schedule_session_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "جدولة جلسة")
            }
        }
    }

    if (showScheduleDialog) {
        ScheduleSessionDialog(
            patients = patients,
            defaultDate = selectedDate,
            onDismiss = { showScheduleDialog = false },
            onSave = { model ->
                viewModel.saveSession(model) { showScheduleDialog = false }
            }
        )
    }

    editingSession?.let { sess ->
        ScheduleSessionDialog(
            patients = patients,
            defaultDate = sess.scheduledDate,
            existingSession = sess,
            onDismiss = { editingSession = null },
            onSave = { model ->
                viewModel.saveSession(model) { editingSession = null }
            }
        )
    }

    startingSession?.let { sess ->
        val dryWt = patientMap[sess.patientId]?.dryWeightKg ?: sess.dryWeightKg
        StartSessionDialog(
            session = sess,
            patientDryWeightKg = dryWt,
            onDismiss = { startingSession = null },
            onStart = { started ->
                viewModel.saveSession(started) { startingSession = null }
            }
        )
    }

    completingSession?.let { sess ->
        CompleteSessionDialog(
            session = sess,
            onDismiss = { completingSession = null },
            onComplete = { completed ->
                viewModel.saveSession(completed) { completingSession = null }
            }
        )
    }

    labScoringSession?.let { sess ->
        QuickQualityLabDialog(
            session = sess,
            onDismiss = { labScoringSession = null },
            onSave = { preBun, postBun, urr, ktv, notes ->
                viewModel.applyQualityToSession(sess, preBun, postBun, urr, ktv, notes) {
                    labScoringSession = null
                }
            }
        )
    }

    deletingSession?.let { sess ->
        ConfirmDeleteDialog(
            title = "حذف الجلسة؟",
            message = "هل تريد حذف جلسة ${sess.scheduledDate} (${ShiftTime.fromRaw(sess.shiftTime).label}) للمريض ${sess.patientName}؟",
            onConfirm = {
                viewModel.deleteSession(sess.id)
                deletingSession = null
            },
            onDismiss = { deletingSession = null }
        )
    }

    if (showNewPatientDialog) {
        PatientFormDialog(
            onDismiss = { showNewPatientDialog = false },
            onSave = { p ->
                viewModel.savePatient(p) { showNewPatientDialog = false }
            }
        )
    }
}

@Composable
fun SessionCard(
    session: DialysisSession,
    patient: Patient?,
    onOpenPatient: () -> Unit,
    onStart: () -> Unit,
    onComplete: () -> Unit,
    onEditSchedule: () -> Unit,
    onScoreLabs: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenPatient)
                ) {
                    Text(
                        text = session.patientName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(ShiftTime.fromRaw(session.shiftTime).label)
                            if (session.stationBed.isNotBlank()) append(" · ${session.stationBed}")
                            if (patient != null) append(" · ${patient.accessType}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                SessionStatusBadge(session.status)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricChip(
                    label = "المدة / التدفق",
                    value = "${session.durationMin}د · ${session.bloodFlowMlMin}",
                    modifier = Modifier.weight(1f)
                )
                MetricChip(
                    label = if (session.status == "COMPLETED") "السحب الفعلي" else "هدف السحب",
                    value = if (session.status == "COMPLETED") "${session.ufAchievedMl} مل" else "${session.ufGoalMl} مل",
                    modifier = Modifier.weight(1f)
                )
                if (session.spKtv > 0.0) {
                    val ktvColor = if (session.spKtv >= 1.2) EmeraldOk else CoralAlert
                    MetricChip(
                        label = "spKt/V · URR",
                        value = "${session.spKtv} · ${session.urrPercent.toInt()}%",
                        highlightColor = ktvColor,
                        modifier = Modifier.weight(1f)
                    )
                } else if (session.preBpSystolic > 0) {
                    MetricChip(
                        label = "الضغط قبل",
                        value = "${session.preBpSystolic}/${session.preBpDiastolic}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (session.complications.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "تنبيه / ملاحظة: ${session.complications}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AmberCaution
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (session.status) {
                    "SCHEDULED" -> {
                        Button(
                            onClick = onStart,
                            modifier = Modifier.weight(1f).testTag("start_session_${session.id}"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("بدء")
                        }
                        OutlinedButton(
                            onClick = onEditSchedule,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Filled.EditCalendar, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("الجدول")
                        }
                    }
                    "IN_PROGRESS" -> {
                        Button(
                            onClick = onComplete,
                            modifier = Modifier.weight(1f).testTag("complete_session_${session.id}"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إنهاء وتقييم")
                        }
                        OutlinedButton(
                            onClick = onEditSchedule,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("تعديل")
                        }
                    }
                    "COMPLETED" -> {
                        OutlinedButton(
                            onClick = onScoreLabs,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (session.spKtv > 0.0) "تحديث تحاليل Kt/V" else "إدخال تحاليل Kt/V")
                        }
                    }
                    else -> {
                        OutlinedButton(
                            onClick = onEditSchedule,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("إعادة جدولة")
                        }
                    }
                }

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "حذف الجلسة",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun QuickQualityLabDialog(
    session: DialysisSession,
    onDismiss: () -> Unit,
    onSave: (preBun: Double, postBun: Double, urr: Double, ktv: Double, note: String) -> Unit
) {
    var preBunText by remember { mutableStateOf(if (session.preBunMgDl > 0) session.preBunMgDl.toString() else "72") }
    var postBunText by remember { mutableStateOf(if (session.postBunMgDl > 0) session.postBunMgDl.toString() else "20") }
    var note by remember { mutableStateOf("") }

    val preBun = preBunText.toDoubleOrNull() ?: 0.0
    val postBun = postBunText.toDoubleOrNull() ?: 0.0
    val postWt = session.postWeightKg.takeIf { it > 0.0 } ?: session.dryWeightKg.takeIf { it > 0.0 } ?: 70.0
    val uf = session.ufAchievedMl.takeIf { it > 0L } ?: session.ufGoalMl
    val quality = DialysisCalculators.calculateDaugirdasKtv(
        preBunMgDl = preBun,
        postBunMgDl = postBun,
        durationMinutes = session.durationMin.coerceAtLeast(60L).toDouble(),
        ufVolumeMl = uf.toDouble(),
        postWeightKg = postWt
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تحاليل كفاءة الغسيل · ${session.patientName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "بناءً على ${session.durationMin} دقيقة، سحب ${uf} مل، والوزن بعد ${postWt} كغ",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "spKt/V: ${quality.spKtv}  ·  URR: ${quality.urrPercent}%",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = quality.grade.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("ملاحظة المختبر / الكفاءة (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(preBun, postBun, quality.urrPercent, quality.spKtv, note) },
                enabled = quality.spKtv > 0.0
            ) {
                Text("حفظ الجودة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
