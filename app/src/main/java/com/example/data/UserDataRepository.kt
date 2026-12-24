package com.example.data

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

class UserDataRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user access." }
        return uid
    }

    fun observeProfile(userId: String): Flow<StudentProfile?> = flow {
        val uid = requireUserId(userId)
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            StudentProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveProfile(userId: String, profile: StudentProfile): Result<Unit> {
        var docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            val safeScale = GpaScale.fromKey(profile.gpaScale)
            val safeGpa = profile.gpaValue.coerceIn(0.0, 20.0)
            val safeLevel = EducationLevel.fromKey(profile.currentLevel).key
            val safeCountries = profile.targetCountries
                .map { it.trim().take(40) }
                .filter { it.isNotBlank() }
                .distinct()
                .take(15)
            val safeBudget = profile.annualBudgetUsd.coerceIn(0L, 200_000L)

            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mapOf(
                    "fullName" to profile.fullName.trim().take(120),
                    "currentLevel" to safeLevel,
                    "streamMajor" to profile.streamMajor.trim().take(120),
                    "gpaScale" to safeScale.key,
                    "gpaValue" to safeGpa,
                    "arabicLevel" to if (profile.arabicLevel in CEFR_LEVELS) profile.arabicLevel else "native",
                    "frenchLevel" to if (profile.frenchLevel in CEFR_LEVELS) profile.frenchLevel else "B2",
                    "englishLevel" to if (profile.englishLevel in CEFR_LEVELS) profile.englishLevel else "B2",
                    "tcfScore" to profile.tcfScore.trim().take(40),
                    "ieltsScore" to profile.ieltsScore.trim().take(40),
                    "targetCountries" to safeCountries,
                    "annualBudgetUsd" to safeBudget,
                    "careerGoals" to profile.careerGoals.trim().take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to profile.fullName.trim().take(120),
                    "currentLevel" to safeLevel,
                    "streamMajor" to profile.streamMajor.trim().take(120),
                    "gpaScale" to safeScale.key,
                    "gpaValue" to safeGpa,
                    "arabicLevel" to if (profile.arabicLevel in CEFR_LEVELS) profile.arabicLevel else "native",
                    "frenchLevel" to if (profile.frenchLevel in CEFR_LEVELS) profile.frenchLevel else "B2",
                    "englishLevel" to if (profile.englishLevel in CEFR_LEVELS) profile.englishLevel else "B2",
                    "tcfScore" to profile.tcfScore.trim().take(40),
                    "ieltsScore" to profile.ieltsScore.trim().take(40),
                    "targetCountries" to safeCountries,
                    "annualBudgetUsd" to safeBudget,
                    "careerGoals" to profile.careerGoals.trim().take(1000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeApplications(userId: String): Flow<List<ApplicationEntry>> = flow {
        val uid = requireUserId(userId)
        val colRef = db.collection("users").document(uid).collection("applications")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ApplicationEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveOrToggleUniversity(
        userId: String,
        university: University,
        shouldSave: Boolean
    ): Result<Unit> {
        val safeUniId = FallbackUniversities.normalizeId(university.id)
        var docPath = "users/$userId/applications/$safeUniId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
                .collection("applications").document(safeUniId)
            docPath = docRef.path

            val existing = docRef.get().await()
            if (!shouldSave) {
                if (existing.exists()) {
                    docRef.delete().await()
                }
                return Result.success(Unit)
            }

            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "universityName" to university.name.trim().take(200),
                        "country" to university.country.trim().take(100),
                        "city" to university.city.trim().take(100),
                        "program" to university.program.trim().take(200),
                        "deadlineIso" to university.deadlineIso.trim().take(40),
                        "portalUrl" to university.portalUrl.trim().take(500),
                        "scholarshipType" to university.scholarshipType.trim().take(120),
                        "saved" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "universityId" to safeUniId,
                        "universityName" to university.name.trim().take(200),
                        "country" to university.country.trim().take(100),
                        "city" to university.city.trim().take(100),
                        "program" to university.program.trim().take(200),
                        "deadlineIso" to university.deadlineIso.trim().take(40),
                        "portalUrl" to university.portalUrl.trim().take(500),
                        "scholarshipType" to university.scholarshipType.trim().take(120),
                        "saved" to true,
                        "status" to ApplicationStatus.SAVED.key,
                        "notes" to "",
                        "applicationDate" to "",
                        "portalRefId" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTrackerEntry(
        userId: String,
        universityId: String,
        status: ApplicationStatus,
        notes: String,
        applicationDate: String,
        portalRefId: String
    ): Result<Unit> {
        val safeUniId = FallbackUniversities.normalizeId(universityId)
        var docPath = "users/$userId/applications/$safeUniId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
                .collection("applications").document(safeUniId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.key,
                    "notes" to notes.trim().take(2000),
                    "applicationDate" to applicationDate.trim().take(40),
                    "portalRefId" to portalRefId.trim().take(120),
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

    suspend fun deleteApplication(userId: String, universityId: String): Result<Unit> {
        val safeUniId = FallbackUniversities.normalizeId(universityId)
        var docPath = "users/$userId/applications/$safeUniId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
                .collection("applications").document(safeUniId)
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

    suspend fun clearAllApplications(userId: String): Result<Unit> {
        val colPath = "users/$userId/applications"
        return try {
            val uid = requireUserId(userId)
            val colRef = db.collection("users").document(uid).collection("applications")
            val snap = colRef.get().await()
            if (!snap.isEmpty) {
                val batch = db.batch()
                snap.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, colPath)
            Result.failure(e)
        }
    }

    fun observeVaultEntries(userId: String): Flow<List<VaultEntry>> = flow {
        val uid = requireUserId(userId)
        val colRef = db.collection("users").document(uid).collection("vault")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VaultEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveVaultEntry(
        userId: String,
        universityId: String,
        docLanguage: AppLanguage,
        motivationLetter: String,
        academicCvBullets: String,
        checklistDone: List<String>
    ): Result<Unit> {
        val safeUniId = FallbackUniversities.normalizeId(universityId)
        var docPath = "users/$userId/vault/$safeUniId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
                .collection("vault").document(safeUniId)
            docPath = docRef.path

            val safeChecklist = checklistDone.distinct().take(30)
            val safeLetter = motivationLetter.take(15_000)
            val safeCv = academicCvBullets.take(10_000)

            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "docLanguage" to docLanguage.code,
                        "motivationLetter" to safeLetter,
                        "academicCvBullets" to safeCv,
                        "checklistDone" to safeChecklist,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "universityId" to safeUniId,
                        "docLanguage" to docLanguage.code,
                        "motivationLetter" to safeLetter,
                        "academicCvBullets" to safeCv,
                        "checklistDone" to safeChecklist,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
