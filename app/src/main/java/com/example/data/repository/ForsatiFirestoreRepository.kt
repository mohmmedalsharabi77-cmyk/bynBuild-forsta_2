package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.JobReportDoc
import com.example.data.model.Opportunity
import com.example.data.model.OpportunityBookmarkDoc
import com.example.data.model.OpportunityCategory
import com.example.data.model.OpportunityStatus
import com.example.data.model.OpportunityType
import com.example.data.model.PlanTier
import com.example.data.model.ReportReason
import com.example.data.model.ReportStatus
import com.example.data.model.UserNotificationDoc
import com.example.data.model.UserProfileDoc
import com.example.data.model.UserResumeDoc
import com.example.data.model.VerifiedOpportunityDoc
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class NewOpportunityInput(
    val title: String,
    val organization: String,
    val category: OpportunityCategory,
    val type: OpportunityType,
    val city: String,
    val country: String,
    val remote: Boolean,
    val description: String,
    val sourceName: String,
    val sourceUrl: String,
    val publishedDateText: String,
    val salaryOrFunding: String?,
    val sponsored: Boolean
)

class ForsatiFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun sanitizeDocId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "doc_${System.currentTimeMillis()}" }

    suspend fun ensureUserProfile(user: FirebaseUser, preferredLanguage: String): Result<Unit> {
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val profile = UserProfileDoc(
                    userId = uid,
                    displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Forsati Member",
                    email = user.email.orEmpty(),
                    specialization = "",
                    city = "",
                    country = "",
                    bio = null,
                    preferredLanguage = preferredLanguage,
                    alertsEnabled = true,
                    planTier = PlanTier.FREE.name
                )
                docRef.set(profile.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun checkIsAdmin(user: FirebaseUser): Boolean {
        if (user.isEmailVerified && user.email == BOOTSTRAP_ADMIN_EMAIL) {
            return true
        }
        return try {
            val doc = db.collection("admins").document(user.uid).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfileDoc?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snap -> snap.toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                logAndRethrowIfNeeded(error, OperationType.GET, "users/$userId", userId)
            }

    suspend fun updateUserProfile(
        userId: String,
        displayName: String,
        specialization: String,
        city: String,
        country: String,
        bio: String?,
        preferredLanguage: String,
        alertsEnabled: Boolean
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val payload = mutableMapOf<String, Any>(
                "displayName" to displayName.trim().take(100).ifBlank { "Forsati Member" },
                "specialization" to specialization.trim().take(100),
                "city" to city.trim().take(80),
                "country" to country.trim().take(80),
                "preferredLanguage" to if (preferredLanguage == "ar") "ar" else "en",
                "alertsEnabled" to alertsEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!bio.isNullOrBlank()) {
                payload["bio"] = bio.trim().take(500)
            }
            db.document(path).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlanTier(userId: String, planTier: PlanTier): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.document(path).update(
                mapOf(
                    "planTier" to planTier.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeResume(userId: String): Flow<UserResumeDoc?> =
        db.collection("users").document(userId).collection("resumes").document("primary")
            .snapshots()
            .map { snap -> snap.toObject(UserResumeDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                logAndRethrowIfNeeded(error, OperationType.GET, "users/$userId/resumes/primary", userId)
            }

    suspend fun saveResume(userId: String, resume: UserResumeDoc): Result<Unit> {
        val path = "users/$userId/resumes/primary"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.document(path)
            val exists = docRef.get().await().exists()
            val normalized = resume.copy(userId = uid)
            if (exists) {
                docRef.update(normalized.toUpdateMap()).await()
            } else {
                docRef.set(normalized.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAiFeedbackToResume(userId: String, feedback: String): Result<Unit> {
        val path = "users/$userId/resumes/primary"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.document(path)
            if (docRef.get().await().exists()) {
                docRef.update(
                    mapOf(
                        "aiFeedback" to feedback.take(4000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeBookmarks(userId: String): Flow<List<OpportunityBookmarkDoc>> =
        db.collection("users").document(userId).collection("bookmarks")
            .snapshots()
            .map { snap ->
                snap.toObjects(OpportunityBookmarkDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logAndRethrowIfNeeded(error, OperationType.LIST, "users/$userId/bookmarks", userId)
            }

    suspend fun toggleBookmark(
        userId: String,
        opportunity: Opportunity,
        currentlySaved: Boolean
    ): Result<Unit> {
        val bookmarkId = sanitizeDocId(opportunity.id)
        val path = "users/$userId/bookmarks/$bookmarkId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.document(path)
            if (currentlySaved) {
                docRef.delete().await()
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "opportunityId" to opportunity.id.take(160),
                    "title" to opportunity.title.take(160),
                    "organization" to opportunity.organization.take(120),
                    "category" to opportunity.category.name,
                    "opportunityType" to opportunity.type.name,
                    "location" to opportunity.city.take(120),
                    "country" to opportunity.country.take(80),
                    "remote" to opportunity.remote,
                    "sourceName" to opportunity.sourceName.take(100),
                    "sourceUrl" to opportunity.sourceUrl.take(500),
                    "publishedDateText" to opportunity.publishedDateText.take(60),
                    "salaryOrFunding" to opportunity.salaryOrFunding?.take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeNotifications(userId: String): Flow<List<UserNotificationDoc>> =
        db.collection("users").document(userId).collection("notifications")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserNotificationDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logAndRethrowIfNeeded(error, OperationType.LIST, "users/$userId/notifications", userId)
            }

    suspend fun createMatchNotification(
        userId: String,
        title: String,
        body: String,
        opportunityId: String,
        sourceUrl: String
    ): Result<Unit> {
        val docId = sanitizeDocId("alert_${opportunityId}_${System.currentTimeMillis()}")
        val path = "users/$userId/notifications/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.document(path).set(
                mapOf(
                    "userId" to uid,
                    "title" to title.take(140),
                    "body" to body.take(500),
                    "opportunityId" to opportunityId.take(160),
                    "sourceUrl" to sourceUrl.take(500),
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(userId: String, notificationId: String): Result<Unit> {
        val path = "users/$userId/notifications/$notificationId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.document(path).update(
                mapOf(
                    "read" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeApprovedOpportunities(userId: String): Flow<List<VerifiedOpportunityDoc>> =
        db.collection("opportunities")
            .whereEqualTo("status", OpportunityStatus.APPROVED.name)
            .snapshots()
            .map { snap ->
                snap.toObjects(VerifiedOpportunityDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logAndRethrowIfNeeded(error, OperationType.LIST, "opportunities(APPROVED)", userId)
            }

    fun observeAllOpportunitiesForAdmin(userId: String): Flow<List<VerifiedOpportunityDoc>> =
        db.collection("opportunities")
            .snapshots()
            .map { snap ->
                snap.toObjects(VerifiedOpportunityDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logAndRethrowIfNeeded(error, OperationType.LIST, "opportunities(ADMIN)", userId)
            }

    suspend fun submitOpportunity(input: NewOpportunityInput, isAdmin: Boolean): Result<Unit> {
        val docRef = db.collection("opportunities").document()
        val path = docRef.path
        return try {
            val uid = requireUserId()
            require(input.title.trim().length >= 3) { "Title must be at least 3 characters." }
            require(input.organization.trim().length >= 2) { "Organization must be at least 2 characters." }
            require(input.country.trim().length >= 2) { "Country must be at least 2 characters." }
            require(input.description.trim().length >= 10) { "Description must be at least 10 characters." }
            require(input.sourceName.trim().length >= 2) { "Official source name is required." }
            require(input.sourceUrl.trim().startsWith("https://")) { "Source URL must start with https://" }
            require(input.publishedDateText.trim().length >= 4) { "Publication date is required." }

            val status = if (isAdmin) OpportunityStatus.APPROVED.name else OpportunityStatus.PENDING.name
            val sponsored = if (isAdmin) input.sponsored else false
            val payload = mutableMapOf<String, Any?>(
                "submittedBy" to uid,
                "title" to input.title.trim().take(140),
                "organization" to input.organization.trim().take(100),
                "category" to input.category.name,
                "opportunityType" to input.type.name,
                "city" to input.city.trim().take(80),
                "country" to input.country.trim().take(80),
                "remote" to input.remote,
                "description" to input.description.trim().take(4000),
                "sourceName" to input.sourceName.trim().take(100),
                "sourceUrl" to input.sourceUrl.trim().take(500),
                "publishedDateText" to input.publishedDateText.trim().take(40),
                "salaryOrFunding" to input.salaryOrFunding?.trim()?.take(100)?.takeIf { it.isNotBlank() },
                "sponsored" to sponsored,
                "status" to status,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun moderateOpportunity(
        opportunityId: String,
        newStatus: OpportunityStatus,
        sponsored: Boolean
    ): Result<Unit> {
        val path = "opportunities/$opportunityId"
        return try {
            requireUserId()
            require(opportunityId.isNotBlank())
            db.document(path).update(
                mapOf(
                    "status" to newStatus.name,
                    "sponsored" to sponsored,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeMyReports(userId: String): Flow<List<JobReportDoc>> =
        db.collection("reports")
            .whereEqualTo("reporterId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(JobReportDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logAndRethrowIfNeeded(error, OperationType.LIST, "reports(mine)", userId)
            }

    fun observeAllReportsForAdmin(userId: String): Flow<List<JobReportDoc>> =
        db.collection("reports")
            .snapshots()
            .map { snap ->
                snap.toObjects(JobReportDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logAndRethrowIfNeeded(error, OperationType.LIST, "reports(ADMIN)", userId)
            }

    suspend fun submitReport(
        opportunity: Opportunity,
        reason: ReportReason,
        details: String
    ): Result<Unit> {
        val docRef = db.collection("reports").document()
        val path = docRef.path
        return try {
            val uid = requireUserId()
            require(details.trim().length >= 5) { "Report details must be at least 5 characters." }
            docRef.set(
                mapOf(
                    "reporterId" to uid,
                    "opportunityId" to opportunity.id.take(160),
                    "opportunityTitle" to opportunity.title.take(140),
                    "sourceName" to opportunity.sourceName.take(100),
                    "sourceUrl" to opportunity.sourceUrl.take(500),
                    "reason" to reason.name,
                    "details" to details.trim().take(1000),
                    "status" to ReportStatus.OPEN.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateReportStatus(reportId: String, status: ReportStatus): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserAccountData(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val userRef = db.collection("users").document(uid)
            for (sub in listOf("bookmarks", "notifications", "resumes")) {
                val docs = userRef.collection(sub).get().await()
                for (doc in docs.documents) {
                    doc.reference.delete().await()
                }
            }
            userRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun logAndRethrowIfNeeded(
        error: Throwable,
        op: OperationType,
        path: String,
        expectedUid: String
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    companion object {
        const val BOOTSTRAP_ADMIN_EMAIL = "mohmmedalsharabi77@gmail.com"
    }
}
