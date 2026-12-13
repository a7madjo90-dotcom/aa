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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.clinical.AdequacyGrade
import com.example.clinical.DialysisCalculators
import com.example.clinical.UfrRisk
import com.example.model.DialysisSession
import com.example.model.Patient
import com.example.model.SessionStatus
import com.example.model.ShiftTime
import com.example.model.UiState
import com.example.ui.components.MetricChip
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.AmberCautionContainer
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralAlertContainer
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.EmeraldOkContainer
import com.example.viewmodel.DialysisViewModel

@Composable
fun CalculatorsScreen(
    viewModel: DialysisViewModel,
    patientsState: UiState<List<Patient>>,
    sessionsState: UiState<List<DialysisSession>>
) {
    var selectedTool by remember { mutableIntStateOf(0) }
    val patients = (patientsState as? UiState.Success)?.data ?: emptyList()
    val sessions = (sessionsState as? UiState.Success)?.data ?: emptyList()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        0 to "جودة Kt/V و URR",
                        1 to "هدف السحب وسلامة UFR",
                        2 to "الكالسيوم × الفوسفور والوصلة"
                    ).forEach { (idx, title) ->
                        FilterChip(
                            selected = selectedTool == idx,
                            onClick = { selectedTool = idx },
                            label = { Text(title) }
                        )
                    }
                }
            }

            when (selectedTool) {
                0 -> item { KtvQualityCalculatorCard(viewModel, patients, sessions) }
                1 -> item { UltrafiltrationSafetyCalculatorCard(patients) }
                else -> item { MineralBoneAndAccessCard() }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KtvQualityCalculatorCard(
    viewModel: DialysisViewModel,
    patients: List<Patient>,
    sessions: List<DialysisSession>
) {
    var preBunText by remember { mutableStateOf("75") }
    var postBunText by remember { mutableStateOf("21") }
    var durationMinText by remember { mutableStateOf("240") }
    var ufMlText by remember { mutableStateOf("2200") }
    var postWeightText by remember { mutableStateOf("70.0") }

    var selectedSession by remember { mutableStateOf<DialysisSession?>(null) }
    var sessionMenuExpanded by remember { mutableStateOf(false) }

    val preBun = preBunText.toDoubleOrNull() ?: 0.0
    val postBun = postBunText.toDoubleOrNull() ?: 0.0
    val durMin = durationMinText.toDoubleOrNull() ?: 0.0
    val ufMl = ufMlText.toDoubleOrNull() ?: 0.0
    val postWt = postWeightText.toDoubleOrNull() ?: 0.0

    val result = DialysisCalculators.calculateDaugirdasKtv(preBun, postBun, durMin, ufMl, postWt)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "حاسبة جودة الغسيل Daugirdas spKt/V و URR",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "تحسب كفاءة الغسيل (spKt/V) ونسبة تصفية اليوريا (URR) وفق إرشادات KDOQI السريرية.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (sessions.isNotEmpty()) {
                ExposedDropdownMenuBox(
                    expanded = sessionMenuExpanded,
                    onExpandedChange = { sessionMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedSession?.let {
                            "${it.patientName} · ${it.scheduledDate} (${SessionStatus.fromRaw(it.status).label})"
                        } ?: "اختياري: تعبئة وحفظ في جلسة مريض",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("ربط بجلسة غسيل") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sessionMenuExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = sessionMenuExpanded,
                        onDismissRequest = { sessionMenuExpanded = false }
                    ) {
                        sessions.take(20).forEach { s ->
                            DropdownMenuItem(
                                text = { Text("${s.patientName} · ${s.scheduledDate} · ${ShiftTime.fromRaw(s.shiftTime).label}") },
                                onClick = {
                                    selectedSession = s
                                    durationMinText = s.durationMin.coerceAtLeast(60L).toString()
                                    val uf = s.ufAchievedMl.takeIf { it > 0L } ?: s.ufGoalMl
                                    if (uf > 0L) ufMlText = uf.toString()
                                    val wt = s.postWeightKg.takeIf { it > 0.0 }
                                        ?: patients.firstOrNull { it.id == s.patientId }?.dryWeightKg
                                        ?: 70.0
                                    postWeightText = wt.toString()
                                    if (s.preBunMgDl > 0.0) preBunText = s.preBunMgDl.toString()
                                    if (s.postBunMgDl > 0.0) postBunText = s.postBunMgDl.toString()
                                    sessionMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = preBunText,
                    onValueChange = { preBunText = it },
                    label = { Text("يوريا قبل (mg/dL)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("ktv_pre_bun_input")
                )
                OutlinedTextField(
                    value = postBunText,
                    onValueChange = { postBunText = it },
                    label = { Text("يوريا بعد (mg/dL)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("ktv_post_bun_input")
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = durationMinText,
                    onValueChange = { durationMinText = it.filter { c -> c.isDigit() } },
                    label = { Text("المدة (دقيقة)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = ufMlText,
                    onValueChange = { ufMlText = it.filter { c -> c.isDigit() } },
                    label = { Text("حجم السحب (مل)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = postWeightText,
                    onValueChange = { postWeightText = it },
                    label = { Text("الوزن بعد (كجم)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            val (bg, fg) = when (result.grade) {
                AdequacyGrade.OPTIMAL, AdequacyGrade.ADEQUATE -> EmeraldOkContainer to EmeraldOk
                AdequacyGrade.SUBOPTIMAL -> AmberCautionContainer to AmberCaution
                AdequacyGrade.INVALID -> CoralAlertContainer to CoralAlert
            }

            Surface(color = bg, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricChip(
                            label = "spKt/V",
                            value = result.spKtv.toString(),
                            highlightColor = fg,
                            modifier = Modifier.weight(1f)
                        )
                        MetricChip(
                            label = "URR",
                            value = "${result.urrPercent}%",
                            highlightColor = fg,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = result.grade.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = fg,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(text = result.recommendation, style = MaterialTheme.typography.bodySmall, color = fg)
                }
            }

            selectedSession?.let { sess ->
                Button(
                    onClick = {
                        viewModel.applyQualityToSession(
                            session = sess,
                            preBunMgDl = preBun,
                            postBunMgDl = postBun,
                            urrPercent = result.urrPercent,
                            spKtv = result.spKtv,
                            noteAppend = "Kt/V=${result.spKtv}, URR=${result.urrPercent}%"
                        )
                    },
                    enabled = result.grade != AdequacyGrade.INVALID,
                    modifier = Modifier.fillMaxWidth().testTag("apply_ktv_to_session_button")
                ) {
                    Text("حفظ Kt/V و URR في جلسة ${sess.patientName}")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UltrafiltrationSafetyCalculatorCard(patients: List<Patient>) {
    var preWtText by remember { mutableStateOf("72.5") }
    var dryWtText by remember { mutableStateOf("70.0") }
    var rinseText by remember { mutableStateOf("200") }
    var oralText by remember { mutableStateOf("150") }
    var hoursText by remember { mutableStateOf("4.0") }
    var patientExpanded by remember { mutableStateOf(false) }
    var selectedPatient by remember { mutableStateOf<Patient?>(null) }

    val plan = DialysisCalculators.calculateUltrafiltrationPlan(
        preWeightKg = preWtText.toDoubleOrNull() ?: 0.0,
        dryWeightKg = dryWtText.toDoubleOrNull() ?: 0.0,
        salinePrimeAndRinseMl = rinseText.toDoubleOrNull() ?: 0.0,
        oralIntakeMl = oralText.toDoubleOrNull() ?: 0.0,
        durationHours = hoursText.toDoubleOrNull() ?: 0.0
    )

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "هدف سحب السوائل وسلامة معدل UFR",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "يحسب صافي هدف السحب شاملاً سوائل الشطف، ويتحقق من أمان معدل السحب (مل/كجم/ساعة) لحماية عضلة القلب.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (patients.isNotEmpty()) {
                ExposedDropdownMenuBox(
                    expanded = patientExpanded,
                    onExpandedChange = { patientExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedPatient?.let { "${it.fullName} (الجاف ${it.dryWeightKg} كجم)" }
                            ?: "اختياري: تعبئة من ملف مريض",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("تعبئة الوزن الجاف والمدة") },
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
                                text = { Text("${p.fullName} · الجاف ${p.dryWeightKg} كجم") },
                                onClick = {
                                    selectedPatient = p
                                    dryWtText = p.dryWeightKg.toString()
                                    preWtText = (p.dryWeightKg + 2.2).toString()
                                    hoursText = (p.targetDurationMin / 60.0).toString()
                                    patientExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = preWtText,
                    onValueChange = { preWtText = it },
                    label = { Text("الوزن قبل (كجم)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dryWtText,
                    onValueChange = { dryWtText = it },
                    label = { Text("الوزن الجاف (كجم)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = rinseText,
                    onValueChange = { rinseText = it.filter { c -> c.isDigit() } },
                    label = { Text("سوائل الشطف (مل)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = oralText,
                    onValueChange = { oralText = it.filter { c -> c.isDigit() } },
                    label = { Text("سوائل فموية (مل)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = hoursText,
                    onValueChange = { hoursText = it },
                    label = { Text("الساعات") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            val (bg, fg) = when (plan.risk) {
                UfrRisk.SAFE -> EmeraldOkContainer to EmeraldOk
                UfrRisk.CAUTION -> AmberCautionContainer to AmberCaution
                UfrRisk.HIGH_RISK -> CoralAlertContainer to CoralAlert
            }
            Surface(color = bg, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricChip("الزيادة (IDWG)", "${plan.interdialyticGainKg} كجم", Modifier.weight(1f), fg)
                        MetricChip("هدف السحب", "${plan.totalUfGoalMl} مل", Modifier.weight(1f), fg)
                        MetricChip("معدل UFR", "${plan.ufRateMlKgHr} مل/كجم/س", Modifier.weight(1.2f), fg)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(plan.risk.label, style = MaterialTheme.typography.titleSmall, color = fg, fontWeight = FontWeight.Bold)
                    Text(plan.guidance, style = MaterialTheme.typography.bodySmall, color = fg)
                }
            }
        }
    }
}

@Composable
private fun MineralBoneAndAccessCard() {
    var caText by remember { mutableStateOf("8.6") }
    var albText by remember { mutableStateOf("3.4") }
    var phosText by remember { mutableStateOf("5.2") }

    val mbd = DialysisCalculators.calculateMineralBone(
        measuredCalciumMgDl = caText.toDoubleOrNull() ?: 8.5,
        albuminGdL = albText.toDoubleOrNull() ?: 4.0,
        phosphorusMgDl = phosText.toDoubleOrNull() ?: 4.5
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("الكالسيوم المصحّح وحاصل الكالسيوم × الفوسفور", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = caText,
                        onValueChange = { caText = it },
                        label = { Text("الكالسيوم (mg/dL)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = albText,
                        onValueChange = { albText = it },
                        label = { Text("الألبومين (g/dL)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = phosText,
                        onValueChange = { phosText = it },
                        label = { Text("الفوسفور (mg/dL)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                val (bg, fg) = if (mbd.productWithinTarget) EmeraldOkContainer to EmeraldOk else CoralAlertContainer to CoralAlert
                Surface(color = bg, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricChip("الكالسيوم المصحح", "${mbd.correctedCalciumMgDl} mg/dL", Modifier.weight(1f), fg)
                            MetricChip("حاصل Ca × P", "${mbd.caPhosphorusProduct} mg²/dL²", Modifier.weight(1f), fg)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(mbd.guidance, style = MaterialTheme.typography.bodySmall, color = fg)
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("الأهداف المرجعية لسلامة الغسيل الكلوي", style = MaterialTheme.typography.titleMedium)
                Text("• كفاءة الغسيل: spKt/V ≥ 1.2 (المستهدف 1.4)، وURR ≥ 65% لجدول 3 جلسات أسبوعياً.", style = MaterialTheme.typography.bodyMedium)
                Text("• معدل سحب السوائل: إبقاء UFR ≤ 10–13 مل/كجم/ساعة لتفادي هبوط الضغط أثناء الجلسة.", style = MaterialTheme.typography.bodyMedium)
                Text("• المعادن والعظام: حاصل Ca × P أقل من 55 mg²/dL²، والفوسفور بين 3.5–5.5 mg/dL.", style = MaterialTheme.typography.bodyMedium)
                Text("• الوصلة الوعائية: التحقق من الارتعاش (Thrill) واللغط المستمر (Bruit) قبل الوخز، وفحص مخرج القسطرة بحثاً عن أي احمرار أو إفرازات.", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
