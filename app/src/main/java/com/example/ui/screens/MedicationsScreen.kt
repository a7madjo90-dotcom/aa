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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.clinical.DialysisCalculators
import com.example.model.ArabicClinicalLabels
import com.example.model.MedicationOrder
import com.example.model.Patient
import com.example.model.UiState
import com.example.ui.components.ClinicalEmptyState
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.MedicationFormDialog
import com.example.ui.components.PatientFormDialog
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.AmberCautionContainer
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.EmeraldOkContainer
import com.example.viewmodel.DialysisViewModel

@Composable
fun MedicationsScreen(
    viewModel: DialysisViewModel,
    patientsState: UiState<List<Patient>>,
    medicationsState: UiState<List<MedicationOrder>>,
    onOpenPatient: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ACTIVE") }
    var showAddMed by remember { mutableStateOf(false) }
    var editingMed by remember { mutableStateOf<MedicationOrder?>(null) }
    var deletingMed by remember { mutableStateOf<MedicationOrder?>(null) }
    var showAddPatient by remember { mutableStateOf(false) }

    val patients = (patientsState as? UiState.Success)?.data ?: emptyList()
    val today = remember { DialysisCalculators.todayIsoDate() }

    Box(modifier = Modifier.fillMaxSize()) {
        when (medicationsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    ClinicalEmptyState(
                        icon = Icons.Filled.MedicalServices,
                        title = "تعذر تحميل الأدوية",
                        description = medicationsState.message
                    )
                }
            }
            is UiState.Success -> {
                val allMeds = medicationsState.data
                val filtered = allMeds.filter { m ->
                    val matchesSearch = searchQuery.isBlank() ||
                        m.drugName.contains(searchQuery, ignoreCase = true) ||
                        m.patientName.contains(searchQuery, ignoreCase = true) ||
                        m.route.contains(searchQuery, ignoreCase = true)
                    val matchesFilter = when (filterMode) {
                        "ACTIVE" -> m.active
                        "INTRA" -> m.active && m.timing == "Intradialytic"
                        "HOLD" -> !m.active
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
                            placeholder = { Text("ابحث باسم الدواء أو المريض...") },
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
                            modifier = Modifier.fillMaxWidth()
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
                                "ACTIVE" to "نشط (${allMeds.count { it.active }})",
                                "INTRA" to "أثناء الغسيل",
                                "HOLD" to "موقوف مؤقتاً (${allMeds.count { !it.active }})",
                                "ALL" to "الكل (${allMeds.size})"
                            ).forEach { (code, label) ->
                                FilterChip(
                                    selected = filterMode == code,
                                    onClick = { filterMode = code },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    if (patients.isEmpty()) {
                        item {
                            ClinicalEmptyState(
                                icon = Icons.Filled.PersonAdd,
                                title = "سجّل مريضاً أولاً",
                                description = "ترتبط الوصفات الدوائية بملفات المرضى.",
                                actionLabel = "تسجيل مريض",
                                onAction = { showAddPatient = true }
                            )
                        }
                    } else if (filtered.isEmpty()) {
                        item {
                            ClinicalEmptyState(
                                icon = Icons.Filled.MedicalServices,
                                title = "لا توجد وصفات دوائية",
                                description = "أضف الإريثروبويتين أو الحديد الوريدي أو الكالسيتريول أو الهيبارين أو رابطات الفوسفور لمرضى الغسيل.",
                                actionLabel = "إضافة وصفة دوائية",
                                onAction = { showAddMed = true }
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { order ->
                            val givenToday = order.lastAdministeredDate == today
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
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${order.drugName} · ${order.dose}",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = order.patientName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.clickable { onOpenPatient(order.patientId) }
                                            )
                                        }
                                        Switch(
                                            checked = order.active,
                                            onCheckedChange = { viewModel.toggleMedicationActive(order.id, it) }
                                        )
                                    }

                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.horizontalScroll(rememberScrollState())
                                    ) {
                                        StatusPill(
                                            text = "${ArabicClinicalLabels.routeLabel(order.route)} · ${ArabicClinicalLabels.timingLabel(order.timing)}",
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.secondary
                                        )
                                        StatusPill(
                                            text = order.frequency,
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (givenToday) {
                                            StatusPill(
                                                text = "أُعطي اليوم",
                                                containerColor = EmeraldOkContainer,
                                                contentColor = EmeraldOk
                                            )
                                        } else if (!order.active) {
                                            StatusPill(
                                                text = "موقوف مؤقتاً",
                                                containerColor = AmberCautionContainer,
                                                contentColor = AmberCaution
                                            )
                                        }
                                    }

                                    if (order.lastAdministeredDate.isNotBlank() && !givenToday) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "آخر إعطاء: ${order.lastAdministeredDate}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (order.notes.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = order.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Spacer(Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (order.active) {
                                            Button(
                                                onClick = { viewModel.markMedicationGivenToday(order.id) },
                                                enabled = !givenToday,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Filled.Check, contentDescription = null)
                                                Spacer(Modifier.width(6.dp))
                                                Text(if (givenToday) "تم التوثيق اليوم" else "توثيق الإعطاء اليوم")
                                            }
                                        }
                                        OutlinedButton(onClick = { editingMed = order }) {
                                            Text("تعديل")
                                        }
                                        IconButton(onClick = { deletingMed = order }) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف الدواء")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (patients.isNotEmpty()) {
            FloatingActionButton(
                onClick = { showAddMed = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("add_medication_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "إضافة وصفة دوائية")
            }
        }
    }

    if (showAddMed) {
        MedicationFormDialog(
            patients = patients,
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

    deletingMed?.let { med ->
        ConfirmDeleteDialog(
            title = "حذف الوصفة الدوائية؟",
            message = "حذف ${med.drugName} (${med.dose}) للمريض ${med.patientName}؟",
            onConfirm = {
                viewModel.deleteMedication(med.id)
                deletingMed = null
            },
            onDismiss = { deletingMed = null }
        )
    }

    if (showAddPatient) {
        PatientFormDialog(
            onDismiss = { showAddPatient = false },
            onSave = { p -> viewModel.savePatient(p) { showAddPatient = false } }
        )
    }
}
