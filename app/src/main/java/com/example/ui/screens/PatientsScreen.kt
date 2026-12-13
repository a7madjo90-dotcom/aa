package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ArabicClinicalLabels
import com.example.model.DialysisSession
import com.example.model.Patient
import com.example.model.ShiftTime
import com.example.model.UiState
import com.example.ui.components.ClinicalEmptyState
import com.example.ui.components.ClinicalStatusBadge
import com.example.ui.components.MetricChip
import com.example.ui.components.PatientFormDialog
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldOk
import com.example.viewmodel.DialysisViewModel

@Composable
fun PatientsScreen(
    viewModel: DialysisViewModel,
    patientsState: UiState<List<Patient>>,
    sessionsState: UiState<List<DialysisSession>>,
    onOpenPatient: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterChip by remember { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(false) }

    val sessions = (sessionsState as? UiState.Success)?.data ?: emptyList()

    Box(modifier = Modifier.fillMaxSize()) {
        when (patientsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    ClinicalEmptyState(
                        icon = Icons.Filled.Group,
                        title = "تعذر تحميل قائمة المرضى",
                        description = patientsState.message
                    )
                }
            }
            is UiState.Success -> {
                val allPatients = patientsState.data
                val filtered = allPatients.filter { p ->
                    val matchesSearch = searchQuery.isBlank() ||
                        p.fullName.contains(searchQuery, ignoreCase = true) ||
                        p.mrn.contains(searchQuery, ignoreCase = true) ||
                        p.stationBed.contains(searchQuery, ignoreCase = true) ||
                        p.accessType.contains(searchQuery, ignoreCase = true)
                    val matchesFilter = when (filterChip) {
                        "STABLE", "WATCH", "CRITICAL" -> p.clinicalStatus == filterChip
                        "MWF", "TTS" -> p.shiftDays == filterChip
                        else -> true
                    }
                    matchesSearch && matchesFilter
                }

                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .align(Alignment.TopCenter)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("ابحث بالاسم أو رقم الملف أو السرير أو الوصلة...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Filled.Clear, contentDescription = "مسح البحث")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("patient_search_input")
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "ALL" to "الكل (${allPatients.size})",
                                "CRITICAL" to "حرج",
                                "WATCH" to "تحت المراقبة",
                                "STABLE" to "مستقر",
                                "MWF" to "إثن/أرب/جمع",
                                "TTS" to "ثلا/خمي/سبت"
                            ).forEach { (code, label) ->
                                FilterChip(
                                    selected = filterChip == code,
                                    onClick = { filterChip = code },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    if (allPatients.isEmpty()) {
                        item {
                            ClinicalEmptyState(
                                icon = Icons.Filled.PersonAdd,
                                title = "أنشئ سجل مرضى الغسيل الكلوي",
                                description = "أضف بيانات المريض، الوزن الجاف، الوصلة الوعائية، وصفة المصفاة، ومواعيد المناوبات.",
                                actionLabel = "تسجيل مريض",
                                onAction = { showAddDialog = true }
                            )
                        }
                    } else if (filtered.isEmpty()) {
                        item {
                            ClinicalEmptyState(
                                icon = Icons.Filled.Search,
                                title = "لا يوجد مرضى مطابقون",
                                description = "عدّل كلمة البحث أو مرشح الحالة السريرية."
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { patient ->
                            val latestKtv = sessions.firstOrNull { it.patientId == patient.id && it.spKtv > 0.0 }
                            PatientRosterCard(
                                patient = patient,
                                latestKtvSession = latestKtv,
                                onClick = { onOpenPatient(patient.id) }
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_patient_fab")
        ) {
            Icon(Icons.Filled.PersonAdd, contentDescription = "إضافة مريض")
        }
    }

    if (showAddDialog) {
        PatientFormDialog(
            onDismiss = { showAddDialog = false },
            onSave = { patient ->
                viewModel.savePatient(patient) { showAddDialog = false }
            }
        )
    }
}

@Composable
private fun PatientRosterCard(
    patient: Patient,
    latestKtvSession: DialysisSession?,
    onClick: () -> Unit
) {
    val initials = patient.fullName
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "م" }

    val shiftDaysShort = when (patient.shiftDays) {
        "MWF" -> "إثن/أرب/جمع"
        "TTS" -> "ثلا/خمي/سبت"
        "Daily" -> "يومي"
        else -> "مخصص"
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("patient_card_${patient.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = patient.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "ملف ${patient.mrn} · ${patient.age} سنة · ${ArabicClinicalLabels.sexLabel(patient.sex)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ClinicalStatusBadge(patient.clinicalStatus)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricChip(
                    label = "الوزن الجاف",
                    value = "${patient.dryWeightKg} كجم",
                    modifier = Modifier.weight(1f)
                )
                MetricChip(
                    label = "الوصلة",
                    value = patient.accessType,
                    modifier = Modifier.weight(0.8f)
                )
                MetricChip(
                    label = "الجدول",
                    value = "$shiftDaysShort · ${ShiftTime.fromRaw(patient.shiftTime).label}",
                    modifier = Modifier.weight(1.1f)
                )
                if (latestKtvSession != null) {
                    MetricChip(
                        label = "آخر Kt/V",
                        value = "${latestKtvSession.spKtv}",
                        highlightColor = if (latestKtvSession.spKtv >= 1.2) EmeraldOk else CoralAlert,
                        modifier = Modifier.weight(0.9f)
                    )
                }
            }
        }
    }
}
