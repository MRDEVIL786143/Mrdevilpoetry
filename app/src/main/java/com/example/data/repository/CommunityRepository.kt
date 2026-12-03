package com.example.data.repository

import android.content.Context
import com.example.data.remote.FirebaseConfigHelper
import com.example.domain.model.CommunityFeedSort
import com.example.domain.model.CommunityPoem
import com.example.domain.model.ReportReason
import com.example.domain.util.ModerationUtils
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class CommunityRepository(private val context: Context) {

    fun isConfigured(): Boolean = FirebaseConfigHelper.isConfigured(context)

    suspend fun ensureSignedInUid(): Result<String> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Community not set up yet"))
        }
        try {
            val auth = FirebaseAuth.getInstance()
            val current = auth.currentUser
            if (current != null) {
                return@withContext Result.success(current.uid)
            }
            val authResult = auth.signInAnonymously().awaitTask()
            val uid = authResult.user?.uid
                ?: return@withContext Result.failure(IllegalStateException("Anonymous authentication failed"))
            Result.success(uid)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchFeed(
        sort: CommunityFeedSort,
        categoryFilter: String?
    ): Result<List<CommunityPoem>> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Community not set up yet"))
        }
        try {
            val uid = ensureSignedInUid().getOrNull()
            val db = FirebaseFirestore.getInstance()
            val orderField = when (sort) {
                CommunityFeedSort.NEWEST -> "createdAt"
                CommunityFeedSort.TRENDING -> "likesCount"
            }

            // Single-field ordering requires zero composite indexes in Firestore
            val snapshot = db.collection(COLLECTION_POEMS)
                .orderBy(orderField, Query.Direction.DESCENDING)
                .limit(100)
                .get()
                .awaitTask()

            val docs = snapshot.documents.filter { doc ->
                val reports = doc.getLong("reportCount") ?: 0L
                val cat = doc.getString("category").orEmpty()
                reports < ModerationUtils.AUTO_HIDE_REPORT_THRESHOLD &&
                    (categoryFilter == null || cat == categoryFilter)
            }

            val poems = coroutineScope {
                docs.map { doc ->
                    async {
                        val poemId = doc.id
                        val likedByMe = if (uid != null) {
                            runCatching {
                                db.collection(COLLECTION_POEMS)
                                    .document(poemId)
                                    .collection("likes")
                                    .document(uid)
                                    .get()
                                    .awaitTask()
                                    .exists()
                            }.getOrDefault(false)
                        } else false

                        val reportedByMe = if (uid != null) {
                            runCatching {
                                db.collection(COLLECTION_POEMS)
                                    .document(poemId)
                                    .collection("reports")
                                    .document(uid)
                                    .get()
                                    .awaitTask()
                                    .exists()
                            }.getOrDefault(false)
                        } else false

                        val ownerUid = doc.getString("uid").orEmpty()
                        CommunityPoem(
                            id = poemId,
                            uid = ownerUid,
                            authorName = doc.getString("authorName").orEmpty().ifBlank { "Poet" },
                            category = doc.getString("category").orEmpty().ifBlank { "Zindagi" },
                            type = doc.getString("type").orEmpty().ifBlank { "2-line sher" },
                            urdu = doc.getString("urdu").orEmpty(),
                            roman = doc.getString("roman").orEmpty(),
                            likesCount = (doc.getLong("likesCount") ?: 0L).coerceAtLeast(0L),
                            reportCount = (doc.getLong("reportCount") ?: 0L).coerceAtLeast(0L),
                            createdAtMillis = doc.getLong("createdAt") ?: 0L,
                            dateAdded = doc.getString("dateAdded").orEmpty(),
                            isLikedByMe = likedByMe,
                            isReportedByMe = reportedByMe,
                            isOwnPost = uid != null && ownerUid == uid
                        )
                    }
                }.awaitAll()
            }.filter { !it.isReportedByMe && it.urdu.isNotBlank() }

            Result.success(poems)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createPost(
        displayName: String,
        category: String,
        type: String,
        urdu: String,
        roman: String
    ): Result<CommunityPoem> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Community not set up yet"))
        }

        when (val validation = ModerationUtils.validatePost(urdu, roman, displayName)) {
            is ModerationUtils.ValidationResult.Invalid -> {
                return@withContext Result.failure(IllegalArgumentException(validation.message))
            }
            ModerationUtils.ValidationResult.Valid -> Unit
        }

        val uidResult = ensureSignedInUid()
        val uid = uidResult.getOrElse { return@withContext Result.failure(it) }

        val cleanName = displayName.trim()
        val cleanUrdu = urdu.trim()
        val cleanRoman = roman.trim()
        val todayUtc = ModerationUtils.todayUtcDate()
        val now = System.currentTimeMillis()
        val postId = UUID.randomUUID().toString()

        try {
            val db = FirebaseFirestore.getInstance()
            val userQuotaRef = db.collection(COLLECTION_USERS).document(uid)
            val poemRef = db.collection(COLLECTION_POEMS).document(postId)

            db.runTransaction { tx ->
                val userSnap = tx.get(userQuotaRef)
                val existingDate = userSnap.getString("dailyDate").orEmpty()
                val existingCount = if (existingDate == todayUtc) {
                    userSnap.getLong("dailyCount") ?: 0L
                } else {
                    0L
                }

                if (existingCount >= ModerationUtils.MAX_POSTS_PER_DAY) {
                    throw IllegalStateException(
                        "Daily limit reached: you can publish up to ${ModerationUtils.MAX_POSTS_PER_DAY} poems per day."
                    )
                }

                tx.set(
                    userQuotaRef,
                    mapOf(
                        "dailyDate" to todayUtc,
                        "dailyCount" to (existingCount + 1L)
                    )
                )

                tx.set(
                    poemRef,
                    mapOf(
                        "uid" to uid,
                        "authorName" to cleanName,
                        "category" to category,
                        "type" to type,
                        "urdu" to cleanUrdu,
                        "roman" to cleanRoman,
                        "likesCount" to 0L,
                        "reportCount" to 0L,
                        "createdAt" to now,
                        "dateAdded" to todayUtc
                    )
                )
            }.awaitTask()

            Result.success(
                CommunityPoem(
                    id = postId,
                    uid = uid,
                    authorName = cleanName,
                    category = category,
                    type = type,
                    urdu = cleanUrdu,
                    roman = cleanRoman,
                    likesCount = 0L,
                    reportCount = 0L,
                    createdAtMillis = now,
                    dateAdded = todayUtc,
                    isLikedByMe = false,
                    isReportedByMe = false,
                    isOwnPost = true
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleLike(poemId: String): Result<Pair<Boolean, Long>> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Community not set up yet"))
        }
        val uid = ensureSignedInUid().getOrElse { return@withContext Result.failure(it) }
        try {
            val db = FirebaseFirestore.getInstance()
            val poemRef = db.collection(COLLECTION_POEMS).document(poemId)
            val likeRef = poemRef.collection("likes").document(uid)

            val result = db.runTransaction { tx ->
                val poemSnap = tx.get(poemRef)
                if (!poemSnap.exists()) throw IllegalStateException("Poem no longer exists")
                val likeSnap = tx.get(likeRef)
                val currentLikes = (poemSnap.getLong("likesCount") ?: 0L).coerceAtLeast(0L)

                if (likeSnap.exists()) {
                    val updatedLikes = (currentLikes - 1L).coerceAtLeast(0L)
                    tx.delete(likeRef)
                    tx.update(poemRef, "likesCount", updatedLikes)
                    Pair(false, updatedLikes)
                } else {
                    val updatedLikes = currentLikes + 1L
                    tx.set(likeRef, mapOf("createdAt" to System.currentTimeMillis()))
                    tx.update(poemRef, "likesCount", updatedLikes)
                    Pair(true, updatedLikes)
                }
            }.awaitTask()

            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reportPoem(poemId: String, reason: ReportReason): Result<Long> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Community not set up yet"))
        }
        val uid = ensureSignedInUid().getOrElse { return@withContext Result.failure(it) }
        try {
            val db = FirebaseFirestore.getInstance()
            val poemRef = db.collection(COLLECTION_POEMS).document(poemId)
            val reportRef = poemRef.collection("reports").document(uid)

            val updatedReports = db.runTransaction { tx ->
                val poemSnap = tx.get(poemRef)
                if (!poemSnap.exists()) throw IllegalStateException("Poem no longer exists")
                val reportSnap = tx.get(reportRef)
                if (reportSnap.exists()) {
                    throw IllegalStateException("You have already reported this poem.")
                }
                val currentReports = (poemSnap.getLong("reportCount") ?: 0L).coerceAtLeast(0L)
                val nextReports = currentReports + 1L
                tx.set(
                    reportRef,
                    mapOf(
                        "reason" to reason.code,
                        "createdAt" to System.currentTimeMillis()
                    )
                )
                tx.update(poemRef, "reportCount", nextReports)
                nextReports
            }.awaitTask()

            Result.success(updatedReports)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteOwnPost(poemId: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Community not set up yet"))
        }
        val uid = ensureSignedInUid().getOrElse { return@withContext Result.failure(it) }
        try {
            val db = FirebaseFirestore.getInstance()
            val poemRef = db.collection(COLLECTION_POEMS).document(poemId)
            val snap = poemRef.get().awaitTask()
            if (snap.exists() && snap.getString("uid") != uid) {
                return@withContext Result.failure(SecurityException("You can only delete your own posts."))
            }
            poemRef.delete().awaitTask()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { exc ->
            if (cont.isActive) cont.resumeWithException(exc)
        }
    }

    companion object {
        const val COLLECTION_POEMS = "community_poems"
        const val COLLECTION_USERS = "community_users"
    }
}
