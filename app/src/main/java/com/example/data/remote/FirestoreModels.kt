package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val email: String? = null,
    val photoUrl: String? = null,
    val developerLevel: String = "Intermediate",
    val favoriteLanguages: List<String> = emptyList(),
    val subscriptionTier: String = "FREE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProjectDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val language: String = "Kotlin",
    val category: String = "Mobile",
    val notes: String = "",
    val status: String = "ACTIVE",
    val githubRepo: String? = null,
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SnippetDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val code: String = "",
    val language: String = "Kotlin",
    val folder: String = "General",
    val tags: List<String> = emptyList(),
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LearningProgressDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseId: String = "",
    val completedLessons: List<String> = emptyList(),
    val bookmarkedLessons: List<String> = emptyList(),
    val lastLessonId: String = "",
    val quizScore: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiSessionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val modelName: String = "",
    val preview: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ApiCollectionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val collectionName: String = "Default",
    val name: String = "",
    val method: String = "GET",
    val url: String = "",
    val headersJson: String = "{}",
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
