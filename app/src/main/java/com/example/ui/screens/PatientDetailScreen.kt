package com.example.ui.screens

import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.clinical.DialysisCalculators
import com.example.model.AccessType
import com.example.model.ArabicClinicalLabels
import com.example.model.ClinicalStatus
import com.example.model.ConditionLog
import com.example.model.DialysisSession
import com.example.model.MedicationOrder
import com.example.model.Patient
import com.example.model.ShiftDays
import com.example.model.ShiftTime
import com.example.model.UiState
import com.example.ui.components.AlertLevelBadge
import com.example.ui.components.ClinicalEmptyState
import com.example.ui.components.ClinicalStatusBadge
import com.example.ui.components.CompleteSessionDialog
import com.example.ui.components.ConditionLogDialog
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.MedicationFormDialog
import com.example.ui.components.MetricChip
import com.example.ui.components.PatientFormDialog
import com.example.ui.components.ScheduleSessionDialog
import com.example.ui.components.StartSessionDialog
import com.example.ui.components.VitalTrendChart
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldOk
import com.example.viewmodel.DialysisViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientDetailScreen(
    patientId: String,
    viewModel: DialysisViewModel,
    patientsState: UiState<List<Patient>>,
    sessionsState: UiState<List<DialysisSession>>,
    medicationsState: UiState<List<MedicationOrder>>,
    vitalsState: UiState<List<ConditionLog>>,
    onBack: () -> Unit
) {
    val patients = (patientsState as? UiState.Success)?.data ?: emptyList()
    val patient = patients.firstOrNull { it.id == patientId }

    val patientSessions = ((sessionsState as? UiState.Success)?.data ?: emptyList())
        .filter { it.patientId == patientId }
    val patientMeds = ((medicationsState as? UiState.Success)?.data ?: emptyList())
        .filter { it.patientId == patientId }
    val patientVitals = ((vitalsState as? UiState.Success)?.data ?: emptyList())
        .filter { it.patientId == patientId }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditPatient by remember { mutableStateOf(false) }
    var showDeletePatient by remember { mutableStateOf(false) }
    var showScheduleSession by remember { mutableStateOf(false) }
    var showAddMed by remember { mutableStateOf(false) }
    var editingMed by remember { mutableStateOf<MedicationOrder?>(null) }
    var showAddVital by remember { mutableStateOf(false) }
    var startingSession by remember { mutableStateOf<DialysisSession?>(null) }
    var completingSession by remember { mutableStateOf<DialysisSession?>(null) }
    var editingSession by remember { mutableStateOf<DialysisSession?>(null) }
    var labScoringSession by remember { mutableStateOf<DialysisSession?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = patient?.fullName ?: "ملف المريض",
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (patient != null) {
                            Text(
                                text = "رقم الملف ${patient.mrn} · ${patient.stationBed.ifBlank { "بدون سرير" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    if (patient != null) {
                        IconButton(onClick = { showEditPatient = true }) {
                            Icon(Icons.Filled.Edit, contentDescription = "تعديل المريض")
                        }
                        IconButton(onClick = { showDeletePatient = true }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف المريض")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        if (patient == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                ClinicalEmptyState(
                    icon = Icons.Filled.MonitorHeart,
                    title = "ملف المريض غير متاح",
                    description = "قد يكون هذا السجل قد تم حذفه.",
                    actionLabel = "رجوع",
                    onAction = onBack
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                listOf(
                    "نظرة عامة",
                    "الجلسات (${patientSessions.size})",
                    "الأدوية (${patientMeds.size})",
                    "العلامات (${patientVitals.size})"
                )
                    .forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(label, maxLines = 1) }
                        )
                    }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .align(Alignment.TopCenter)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            item {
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
                                            Text("الحالة السريرية", style = MaterialTheme.typography.titleSmall)
                                            ClinicalStatusBadge(patient.clinicalStatus)
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            ClinicalStatus.entries.forEach { st ->
                                                FilterChip(
                                                    selected = patient.clinicalStatus == st.code,
                                                    onClick = { viewModel.updatePatientStatus(patient.id, st.code) },
                                                    label = { Text(st.label) }
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            MetricChip("الوزن الجاف", "${patient.dryWeightKg} كجم", Modifier.weight(1f))
                                            MetricChip("المدة", "${patient.targetDurationMin} د", Modifier.weight(1f))
                                            MetricChip("Qb / Qd", "${patient.bloodFlowMlMin}/${patient.dialysateFlowMlMin}", Modifier.weight(1f))
                                        }
                                    }
                                }
                            }

                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("وصفة الغسيل الكلوي والوصلة", style = MaterialTheme.typography.titleMedium)
                                        ProfileLine(
                                            "الوصلة الوعائية",
                                            "${AccessType.fromRaw(patient.accessType).fullName} · ${patient.accessSite.ifBlank { "غير محدد" }}"
                                        )
                                        ProfileLine(
                                            "المناوبة والمحطة",
                                            "${ShiftDays.fromRaw(patient.shiftDays).label} · ${ShiftTime.fromRaw(patient.shiftTime).label} · ${patient.stationBed.ifBlank { "غير مخصص" }}"
                                        )
                                        ProfileLine("المصفاة (Dialyzer)", patient.dialyzerType.ifBlank { "عالي النفاذية قياسي" })
                                        ProfileLine("بروتوكول الهيبارين", patient.heparinProtocol.ifBlank { "البروتوكول القياسي للقسم" })
                                        ProfileLine("الحساسيات الدوائية", patient.allergies.ifBlank { "لا توجد حساسية معروفة" })
                                        if (patient.notes.isNotBlank()) {
                                            ProfileLine("ملاحظات سريرية", patient.notes)
                                        }
                                    }
                                }
                            }

                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(onClick = { showScheduleSession = true }) {
                                        Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("جدولة جلسة")
                                    }
                                    OutlinedButton(onClick = { showAddMed = true }) {
                                        Icon(Icons.Filled.MedicalServices, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("إضافة دواء")
                                    }
                                    OutlinedButton(onClick = { showAddVital = true }) {
                                        Icon(Icons.Filled.MonitorHeart, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("تسجيل العلامات")
                                    }
                                }
                            }
                        }

                        1 -> {
                            item {
                                Button(
                                    onClick = { showScheduleSession = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("جدولة جلسة للمريض ${patient.fullName}")
                                }
                            }
                            if (patientSessions.isEmpty()) {
                                item {
                                    ClinicalEmptyState(
                                        icon = Icons.Filled.CalendarMonth,
                                        title = "لا توجد جلسات مسجلة",
                                        description = "قم بجدولة جلسة قادمة أو توثيق جلسة مكتملة."
                                    )
                                }
                            } else {
                                items(patientSessions, key = { it.id }) { sess ->
                                    SessionCard(
                                        session = sess,
                                        patient = patient,
                                        onOpenPatient = {},
                                        onStart = { startingSession = sess },
                                        onComplete = { completingSession = sess },
                                        onEditSchedule = { editingSession = sess },
                                        onScoreLabs = { labScoringSession = sess },
                                        onDelete = { viewModel.deleteSession(sess.id) }
                                    )
                                }
                            }
                        }

                        2 -> {
                            item {
                                Button(
                                    onClick = { showAddMed = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("إضافة وصفة دوائية")
                                }
                            }
                            if (patientMeds.isEmpty()) {
                                item {
                                    ClinicalEmptyState(
                                        icon = Icons.Filled.MedicalServices,
                                        title = "لا توجد أدوية موصوفة",
                                        description = "أضف الإريثروبويتين، الحديد الوريدي، مميعات الدم، أو علاجات الكلى المزمنة."
                                    )
                                }
                            } else {
                                items(patientMeds, key = { it.id }) { med ->
                                    PatientMedicationCard(
                                        order = med,
                                        onMarkGiven = { viewModel.markMedicationGivenToday(med.id) },
                                        onToggleActive = { viewModel.toggleMedicationActive(med.id, it) },
                                        onEdit = { editingMed = med },
                                        onDelete = { viewModel.deleteMedication(med.id) }
                                    )
                                }
                            }
                        }

                        3 -> {
                            item {
                                Button(
                                    onClick = { showAddVital = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("تسجيل فحص الحالة والعلامات الحيوية")
                                }
                            }
                            if (patientVitals.size >= 2) {
                                item {
                                    VitalTrendChart(
                                        logs = patientVitals,
                                        dryWeightKg = patient.dryWeightKg
                                    )
                                }
                            }
                            if (patientVitals.isEmpty()) {
                                item {
                                    ClinicalEmptyState(
                                        icon = Icons.Filled.MonitorHeart,
                                        title = "لا توجد سجلات حالة بعد",
                                        description = "سجّل ضغط الدم، الوزن، تشبع الأكسجين، البوتاسيوم، الهيموغلوبين، والأعراض لمتابعة الاستقرار السريري."
                                    )
                                }
                            } else {
                                items(patientVitals, key = { it.id }) { log ->
                                    ConditionLogCard(
                                        log = log,
                                        dryWeightKg = patient.dryWeightKg,
                                        onDelete = { viewModel.deleteConditionLog(log.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditPatient && patient != null) {
        PatientFormDialog(
            existing = patient,
            onDismiss = { showEditPatient = false },
            onSave = { updated -> viewModel.savePatient(updated) { showEditPatient = false } }
        )
    }

    if (showDeletePatient && patient != null) {
        ConfirmDeleteDialog(
            title = "حذف ملف المريض؟",
            message = "سيتم حذف ملف ${patient.fullName} وجميع جلساته وأدويته وسجلات العلامات الحيوية الخاصة به.",
            onConfirm = {
                viewModel.deletePatient(patient.id) {
                    showDeletePatient = false
                    onBack()
                }
            },
            onDismiss = { showDeletePatient = false }
        )
    }

    if (showScheduleSession && patient != null) {
        ScheduleSessionDialog(
            patients = patients,
            defaultDate = DialysisCalculators.todayIsoDate(),
            preselectedPatient = patient,
            onDismiss = { showScheduleSession = false },
            onSave = { sess -> viewModel.saveSession(sess) { showScheduleSession = false } }
        )
    }

    if (showAddMed && patient != null) {
        MedicationFormDialog(
            patients = patients,
            preselectedPatient = patient,
            onDismiss = { showAddMed = false },
            onSave = { order -> viewModel.saveMedication(order) { showAddMed = false } }
        )
    }

    editingMed?.let { med ->
        MedicationFormDialog(
            patients = patients,
            existing = med,
            onDismiss = { editingMed = null },
            onSave = { order -> viewModel.saveMedication(order) { editingMed = null } }
        )
    }

    if (showAddVital && patient != null) {
        ConditionLogDialog(
            patient = patient,
            onDismiss = { showAddVital = false },
            onSave = { log -> viewModel.addConditionLog(log) { showAddVital = false } }
        )
    }

    startingSession?.let { sess ->
        StartSessionDialog(
            session = sess,
            patientDryWeightKg = patient?.dryWeightKg ?: sess.dryWeightKg,
            onDismiss = { startingSession = null },
            onStart = { started -> viewModel.saveSession(started) { startingSession = null } }
        )
    }

    completingSession?.let { sess ->
        CompleteSessionDialog(
            session = sess,
            onDismiss = { completingSession = null },
            onComplete = { completed -> viewModel.saveSession(completed) { completingSession = null } }
        )
    }

    editingSession?.let { sess ->
        ScheduleSessionDialog(
            patients = patients,
            defaultDate = sess.scheduledDate,
            existingSession = sess,
            onDismiss = { editingSession = null },
            onSave = { updated -> viewModel.saveSession(updated) { editingSession = null } }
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
}

@Composable
private fun ProfileLine(label: String, value: String) {
    Column {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun PatientMedicationCard(
    order: MedicationOrder,
    onMarkGiven: () -> Unit,
    onToggleActive: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "${order.drugName} · ${order.dose}", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${ArabicClinicalLabels.routeLabel(order.route)} · ${ArabicClinicalLabels.timingLabel(order.timing)} · ${order.frequency}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = order.active, onCheckedChange = onToggleActive)
            }
            if (order.lastAdministeredDate.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "آخر إعطاء: ${order.lastAdministeredDate}",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldOk
                )
            }
            if (order.notes.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(text = order.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (order.active) {
                    Button(onClick = onMarkGiven, modifier = Modifier.weight(1f)) {
                        Text("توثيق الإعطاء اليوم")
                    }
                }
                OutlinedButton(onClick = onEdit) { Text("تعديل") }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف الدواء")
                }
            }
        }
    }
}

@Composable
private fun ConditionLogCard(
    log: ConditionLog,
    dryWeightKg: Double,
    onDelete: () -> Unit
) {
    val map = DialysisCalculators.calculateMap(log.bpSystolic, log.bpDiastolic)
    val deltaKg = ((log.weightKg - dryWeightKg) * 10.0).toInt() / 10.0

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = log.recordedDate,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AlertLevelBadge(log.alertLevel)
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف السجل")
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricChip("الضغط (MAP)", "${log.bpSystolic}/${log.bpDiastolic} ($map)", Modifier.weight(1.2f))
                MetricChip("النبض / الأكسجين", "${log.heartRate} · ${log.spo2Percent}%", Modifier.weight(1f))
                MetricChip("الوزن (الفرق)", "${log.weightKg} كجم (${if (deltaKg >= 0) "+" else ""}$deltaKg)", Modifier.weight(1.2f))
            }
            if (log.hemoglobinGdl > 0.0 || log.potassiumMeqL > 0.0 || log.phosphorusMgDl > 0.0) {
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (log.hemoglobinGdl > 0.0) {
                        MetricChip("الهيموغلوبين", "${log.hemoglobinGdl} g/dL", Modifier.weight(1f))
                    }
                    if (log.potassiumMeqL > 0.0) {
                        val kColor = if (log.potassiumMeqL >= 5.5) CoralAlert else MaterialTheme.colorScheme.onSurface
                        MetricChip("البوتاسيوم", "${log.potassiumMeqL} mEq/L", Modifier.weight(1f), highlightColor = kColor)
                    }
                    if (log.phosphorusMgDl > 0.0) {
                        MetricChip("الفوسفور", "${log.phosphorusMgDl} mg/dL", Modifier.weight(1f))
                    }
                }
            }
            if (log.symptoms.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "الأعراض: ${log.symptoms}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
