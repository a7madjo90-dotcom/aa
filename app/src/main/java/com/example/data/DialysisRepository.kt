package com.example.data

import android.content.Context
import com.example.R
import com.example.model.ConditionLog
import com.example.model.DialysisSession
import com.example.model.MedicationOrder
import com.example.model.Patient
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class DialysisRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Clinician must be signed in with Google before accessing records.")
    }

    private fun <T> observeCollection(
        userId: String,
        collectionName: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch for $collectionName" }
        val path = "users/$uid/$collectionName"
        emitAll(
            db.collection("users").document(uid).collection(collectionName)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePatients(userId: String): Flow<List<Patient>> =
        observeCollection(userId, "patients", Patient::class.java)

    fun observeSessions(userId: String): Flow<List<DialysisSession>> =
        observeCollection(userId, "sessions", DialysisSession::class.java)

    fun observeMedications(userId: String): Flow<List<MedicationOrder>> =
        observeCollection(userId, "medications", MedicationOrder::class.java)

    fun observeConditionLogs(userId: String): Flow<List<ConditionLog>> =
        observeCollection(userId, "vitals", ConditionLog::class.java)

    suspend fun addPatient(patient: Patient): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/patients"
        return try {
            val uid = requireUserId()
            validatePatient(patient)
            val docRef = db.collection("users").document(uid).collection("patients").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "fullName" to patient.fullName.trim().take(80),
                "mrn" to patient.mrn.trim().take(30),
                "age" to patient.age.coerceIn(1L, 120L),
                "sex" to patient.sex.takeIf { it in listOf("M", "F", "Other") }.orEmpty().ifEmpty { "M" },
                "dryWeightKg" to patient.dryWeightKg.coerceIn(20.0, 250.0),
                "accessType" to patient.accessType.takeIf { it in listOf("AVF", "AVG", "CVC") }.orEmpty().ifEmpty { "AVF" },
                "accessSite" to patient.accessSite.trim().take(80),
                "dialyzerType" to patient.dialyzerType.trim().take(60),
                "shiftDays" to patient.shiftDays.takeIf { it in listOf("MWF", "TTS", "Daily", "Custom") }.orEmpty().ifEmpty { "MWF" },
                "shiftTime" to patient.shiftTime.takeIf { it in listOf("Morning", "Afternoon", "Evening") }.orEmpty().ifEmpty { "Morning" },
                "stationBed" to patient.stationBed.trim().take(30),
                "targetDurationMin" to patient.targetDurationMin.coerceIn(60L, 480L),
                "bloodFlowMlMin" to patient.bloodFlowMlMin.coerceIn(100L, 600L),
                "dialysateFlowMlMin" to patient.dialysateFlowMlMin.coerceIn(300L, 800L),
                "heparinProtocol" to patient.heparinProtocol.trim().take(100),
                "allergies" to patient.allergies.trim().take(200),
                "clinicalStatus" to patient.clinicalStatus.takeIf { it in listOf("STABLE", "WATCH", "CRITICAL") }.orEmpty().ifEmpty { "STABLE" },
                "notes" to patient.notes.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePatient(patient: Patient): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/patients/${patient.id}"
        return try {
            val uid = requireUserId()
            require(patient.id.isNotBlank()) { "Patient ID is required for update." }
            validatePatient(patient)
            val docRef = db.collection("users").document(uid).collection("patients").document(patient.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "fullName" to patient.fullName.trim().take(80),
                    "mrn" to patient.mrn.trim().take(30),
                    "age" to patient.age.coerceIn(1L, 120L),
                    "sex" to patient.sex.takeIf { it in listOf("M", "F", "Other") }.orEmpty().ifEmpty { "M" },
                    "dryWeightKg" to patient.dryWeightKg.coerceIn(20.0, 250.0),
                    "accessType" to patient.accessType.takeIf { it in listOf("AVF", "AVG", "CVC") }.orEmpty().ifEmpty { "AVF" },
                    "accessSite" to patient.accessSite.trim().take(80),
                    "dialyzerType" to patient.dialyzerType.trim().take(60),
                    "shiftDays" to patient.shiftDays.takeIf { it in listOf("MWF", "TTS", "Daily", "Custom") }.orEmpty().ifEmpty { "MWF" },
                    "shiftTime" to patient.shiftTime.takeIf { it in listOf("Morning", "Afternoon", "Evening") }.orEmpty().ifEmpty { "Morning" },
                    "stationBed" to patient.stationBed.trim().take(30),
                    "targetDurationMin" to patient.targetDurationMin.coerceIn(60L, 480L),
                    "bloodFlowMlMin" to patient.bloodFlowMlMin.coerceIn(100L, 600L),
                    "dialysateFlowMlMin" to patient.dialysateFlowMlMin.coerceIn(300L, 800L),
                    "heparinProtocol" to patient.heparinProtocol.trim().take(100),
                    "allergies" to patient.allergies.trim().take(200),
                    "clinicalStatus" to patient.clinicalStatus.takeIf { it in listOf("STABLE", "WATCH", "CRITICAL") }.orEmpty().ifEmpty { "STABLE" },
                    "notes" to patient.notes.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePatientStatus(patientId: String, status: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/patients/$patientId"
        return try {
            val uid = requireUserId()
            require(patientId.isNotBlank()) { "Patient ID required." }
            require(status in listOf("STABLE", "WATCH", "CRITICAL")) { "Invalid status." }
            val docRef = db.collection("users").document(uid).collection("patients").document(patientId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "clinicalStatus" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePatient(patientId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/patients/$patientId"
        return try {
            val uid = requireUserId()
            require(patientId.isNotBlank()) { "Patient ID required." }
            val userRef = db.collection("users").document(uid)
            val patientRef = userRef.collection("patients").document(patientId)
            docPath = patientRef.path

            val sessionDocs = userRef.collection("sessions").whereEqualTo("patientId", patientId).get().await()
            val medDocs = userRef.collection("medications").whereEqualTo("patientId", patientId).get().await()
            val vitalDocs = userRef.collection("vitals").whereEqualTo("patientId", patientId).get().await()

            val allRefs = buildList {
                addAll(sessionDocs.documents.map { it.reference })
                addAll(medDocs.documents.map { it.reference })
                addAll(vitalDocs.documents.map { it.reference })
                add(patientRef)
            }
            allRefs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addSession(session: DialysisSession): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions"
        return try {
            val uid = requireUserId()
            validateSession(session)
            val docRef = db.collection("users").document(uid).collection("sessions").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "patientId" to session.patientId,
                "patientName" to session.patientName.trim().take(80),
                "stationBed" to session.stationBed.trim().take(30),
                "scheduledDate" to session.scheduledDate.trim().take(20),
                "shiftTime" to session.shiftTime.takeIf { it in listOf("Morning", "Afternoon", "Evening") }.orEmpty().ifEmpty { "Morning" },
                "status" to session.status.takeIf { it in listOf("SCHEDULED", "IN_PROGRESS", "COMPLETED", "MISSED") }.orEmpty().ifEmpty { "SCHEDULED" },
                "preWeightKg" to session.preWeightKg.coerceIn(0.0, 300.0),
                "postWeightKg" to session.postWeightKg.coerceIn(0.0, 300.0),
                "dryWeightKg" to session.dryWeightKg.coerceIn(0.0, 300.0),
                "ufGoalMl" to session.ufGoalMl.coerceIn(0L, 8000L),
                "ufAchievedMl" to session.ufAchievedMl.coerceIn(0L, 8000L),
                "durationMin" to session.durationMin.coerceIn(0L, 600L),
                "bloodFlowMlMin" to session.bloodFlowMlMin.coerceIn(0L, 600L),
                "preBpSystolic" to session.preBpSystolic.coerceIn(0L, 300L),
                "preBpDiastolic" to session.preBpDiastolic.coerceIn(0L, 200L),
                "postBpSystolic" to session.postBpSystolic.coerceIn(0L, 300L),
                "postBpDiastolic" to session.postBpDiastolic.coerceIn(0L, 200L),
                "heartRateBpm" to session.heartRateBpm.coerceIn(0L, 250L),
                "tempCelsius" to session.tempCelsius.coerceIn(30.0, 43.0),
                "preBunMgDl" to session.preBunMgDl.coerceIn(0.0, 300.0),
                "postBunMgDl" to session.postBunMgDl.coerceIn(0.0, 300.0),
                "urrPercent" to session.urrPercent.coerceIn(0.0, 100.0),
                "spKtv" to session.spKtv.coerceIn(0.0, 5.0),
                "accessCondition" to session.accessCondition.takeIf { it in listOf("GOOD", "BRUISE", "LOW_FLOW", "INFECTED") }.orEmpty().ifEmpty { "GOOD" },
                "complications" to session.complications.trim().take(300),
                "clinicalNotes" to session.clinicalNotes.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSession(session: DialysisSession): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions/${session.id}"
        return try {
            val uid = requireUserId()
            require(session.id.isNotBlank()) { "Session ID required." }
            validateSession(session)
            val docRef = db.collection("users").document(uid).collection("sessions").document(session.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "stationBed" to session.stationBed.trim().take(30),
                    "scheduledDate" to session.scheduledDate.trim().take(20),
                    "shiftTime" to session.shiftTime.takeIf { it in listOf("Morning", "Afternoon", "Evening") }.orEmpty().ifEmpty { "Morning" },
                    "status" to session.status.takeIf { it in listOf("SCHEDULED", "IN_PROGRESS", "COMPLETED", "MISSED") }.orEmpty().ifEmpty { "SCHEDULED" },
                    "preWeightKg" to session.preWeightKg.coerceIn(0.0, 300.0),
                    "postWeightKg" to session.postWeightKg.coerceIn(0.0, 300.0),
                    "dryWeightKg" to session.dryWeightKg.coerceIn(0.0, 300.0),
                    "ufGoalMl" to session.ufGoalMl.coerceIn(0L, 8000L),
                    "ufAchievedMl" to session.ufAchievedMl.coerceIn(0L, 8000L),
                    "durationMin" to session.durationMin.coerceIn(0L, 600L),
                    "bloodFlowMlMin" to session.bloodFlowMlMin.coerceIn(0L, 600L),
                    "preBpSystolic" to session.preBpSystolic.coerceIn(0L, 300L),
                    "preBpDiastolic" to session.preBpDiastolic.coerceIn(0L, 200L),
                    "postBpSystolic" to session.postBpSystolic.coerceIn(0L, 300L),
                    "postBpDiastolic" to session.postBpDiastolic.coerceIn(0L, 200L),
                    "heartRateBpm" to session.heartRateBpm.coerceIn(0L, 250L),
                    "tempCelsius" to session.tempCelsius.coerceIn(30.0, 43.0),
                    "preBunMgDl" to session.preBunMgDl.coerceIn(0.0, 300.0),
                    "postBunMgDl" to session.postBunMgDl.coerceIn(0.0, 300.0),
                    "urrPercent" to session.urrPercent.coerceIn(0.0, 100.0),
                    "spKtv" to session.spKtv.coerceIn(0.0, 5.0),
                    "accessCondition" to session.accessCondition.takeIf { it in listOf("GOOD", "BRUISE", "LOW_FLOW", "INFECTED") }.orEmpty().ifEmpty { "GOOD" },
                    "complications" to session.complications.trim().take(300),
                    "clinicalNotes" to session.clinicalNotes.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCompletedSessionQuality(
        sessionId: String,
        preBunMgDl: Double,
        postBunMgDl: Double,
        urrPercent: Double,
        spKtv: Double,
        clinicalNotes: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions/$sessionId"
        return try {
            val uid = requireUserId()
            require(sessionId.isNotBlank()) { "Session ID required." }
            val docRef = db.collection("users").document(uid).collection("sessions").document(sessionId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "preBunMgDl" to preBunMgDl.coerceIn(0.0, 300.0),
                    "postBunMgDl" to postBunMgDl.coerceIn(0.0, 300.0),
                    "urrPercent" to urrPercent.coerceIn(0.0, 100.0),
                    "spKtv" to spKtv.coerceIn(0.0, 5.0),
                    "clinicalNotes" to clinicalNotes.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSession(sessionId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/sessions/$sessionId"
        return try {
            val uid = requireUserId()
            require(sessionId.isNotBlank()) { "Session ID required." }
            val docRef = db.collection("users").document(uid).collection("sessions").document(sessionId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addMedication(order: MedicationOrder): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/medications"
        return try {
            val uid = requireUserId()
            validateMedication(order)
            val docRef = db.collection("users").document(uid).collection("medications").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "patientId" to order.patientId,
                "patientName" to order.patientName.trim().take(80),
                "drugName" to order.drugName.trim().take(100),
                "dose" to order.dose.trim().take(50),
                "route" to order.route.takeIf { it in listOf("IV", "SC", "PO", "Dialyzer") }.orEmpty().ifEmpty { "IV" },
                "frequency" to order.frequency.trim().take(60),
                "timing" to order.timing.takeIf { it in listOf("Pre-HD", "Intradialytic", "Post-HD", "Home") }.orEmpty().ifEmpty { "Intradialytic" },
                "active" to order.active,
                "lastAdministeredDate" to order.lastAdministeredDate.trim().take(20),
                "notes" to order.notes.trim().take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMedication(order: MedicationOrder): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/medications/${order.id}"
        return try {
            val uid = requireUserId()
            require(order.id.isNotBlank()) { "Medication ID required." }
            validateMedication(order)
            val docRef = db.collection("users").document(uid).collection("medications").document(order.id)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "drugName" to order.drugName.trim().take(100),
                    "dose" to order.dose.trim().take(50),
                    "route" to order.route.takeIf { it in listOf("IV", "SC", "PO", "Dialyzer") }.orEmpty().ifEmpty { "IV" },
                    "frequency" to order.frequency.trim().take(60),
                    "timing" to order.timing.takeIf { it in listOf("Pre-HD", "Intradialytic", "Post-HD", "Home") }.orEmpty().ifEmpty { "Intradialytic" },
                    "active" to order.active,
                    "lastAdministeredDate" to order.lastAdministeredDate.trim().take(20),
                    "notes" to order.notes.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleMedicationActive(medId: String, active: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/medications/$medId"
        return try {
            val uid = requireUserId()
            require(medId.isNotBlank()) { "Medication ID required." }
            val docRef = db.collection("users").document(uid).collection("medications").document(medId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markMedicationGiven(medId: String, dateStr: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/medications/$medId"
        return try {
            val uid = requireUserId()
            require(medId.isNotBlank()) { "Medication ID required." }
            val docRef = db.collection("users").document(uid).collection("medications").document(medId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "lastAdministeredDate" to dateStr.trim().take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMedication(medId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/medications/$medId"
        return try {
            val uid = requireUserId()
            require(medId.isNotBlank()) { "Medication ID required." }
            val docRef = db.collection("users").document(uid).collection("medications").document(medId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addConditionLog(log: ConditionLog): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/vitals"
        return try {
            val uid = requireUserId()
            validateConditionLog(log)
            val docRef = db.collection("users").document(uid).collection("vitals").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "patientId" to log.patientId,
                "patientName" to log.patientName.trim().take(80),
                "recordedDate" to log.recordedDate.trim().take(30),
                "bpSystolic" to log.bpSystolic.coerceIn(40L, 300L),
                "bpDiastolic" to log.bpDiastolic.coerceIn(20L, 200L),
                "heartRate" to log.heartRate.coerceIn(25L, 250L),
                "spo2Percent" to log.spo2Percent.coerceIn(50L, 100L),
                "weightKg" to log.weightKg.coerceIn(20.0, 300.0),
                "hemoglobinGdl" to log.hemoglobinGdl.coerceIn(0.0, 25.0),
                "potassiumMeqL" to log.potassiumMeqL.coerceIn(0.0, 12.0),
                "phosphorusMgDl" to log.phosphorusMgDl.coerceIn(0.0, 20.0),
                "alertLevel" to log.alertLevel.takeIf { it in listOf("NORMAL", "CAUTION", "ALERT") }.orEmpty().ifEmpty { "NORMAL" },
                "symptoms" to log.symptoms.trim().take(250),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteConditionLog(vitalId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/vitals/$vitalId"
        return try {
            val uid = requireUserId()
            require(vitalId.isNotBlank()) { "Log ID required." }
            val docRef = db.collection("users").document(uid).collection("vitals").document(vitalId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun validatePatient(p: Patient) {
        require(p.fullName.isNotBlank() && p.fullName.length <= 80) { "Patient name must be 1–80 characters." }
        require(p.mrn.isNotBlank() && p.mrn.length <= 30) { "MRN must be 1–30 characters." }
        require(p.age in 1L..120L) { "Age must be between 1 and 120." }
        require(p.dryWeightKg in 20.0..250.0) { "Dry weight must be 20–250 kg." }
    }

    private fun validateSession(s: DialysisSession) {
        require(s.patientId.isNotBlank()) { "Patient must be selected." }
        require(s.patientName.isNotBlank()) { "Patient name required." }
        require(s.scheduledDate.length in 8..20) { "Valid scheduled date required." }
    }

    private fun validateMedication(m: MedicationOrder) {
        require(m.patientId.isNotBlank()) { "Patient must be selected." }
        require(m.drugName.isNotBlank() && m.drugName.length <= 100) { "Drug name required." }
        require(m.dose.isNotBlank() && m.dose.length <= 50) { "Dose required." }
        require(m.frequency.isNotBlank() && m.frequency.length <= 60) { "Frequency required." }
    }

    private fun validateConditionLog(v: ConditionLog) {
        require(v.patientId.isNotBlank()) { "Patient must be selected." }
        require(v.recordedDate.isNotBlank()) { "Recorded date/time required." }
        require(v.bpSystolic in 40L..300L) { "Systolic BP must be 40–300 mmHg." }
        require(v.bpDiastolic in 20L..200L) { "Diastolic BP must be 20–200 mmHg." }
        require(v.heartRate in 25L..250L) { "Heart rate must be 25–250 bpm." }
        require(v.spo2Percent in 50L..100L) { "SpO2 must be 50–100%." }
        require(v.weightKg in 20.0..300.0) { "Weight must be 20–300 kg." }
    }
}
