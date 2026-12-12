package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val specialization: String = "",
    val city: String = "",
    val country: String = "",
    val bio: String? = null,
    val preferredLanguage: String = "en",
    val alertsEnabled: Boolean = true,
    val planTier: String = PlanTier.FREE.name,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val base = mutableMapOf<String, Any?>(
            "userId" to userId,
            "displayName" to displayName.take(100),
            "email" to email.take(160),
            "specialization" to specialization.take(100),
            "city" to city.take(80),
            "country" to country.take(80),
            "bio" to bio?.take(500),
            "preferredLanguage" to if (preferredLanguage == "ar") "ar" else "en",
            "alertsEnabled" to alertsEnabled,
            "planTier" to PlanTier.FREE.name,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return base.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class UserResumeDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val headline: String = "",
    val email: String = "",
    val phone: String = "",
    val city: String = "",
    val country: String = "",
    val summary: String = "",
    val skills: List<String> = emptyList(),
    val experience: String = "",
    val education: String = "",
    val languages: List<String> = emptyList(),
    val portfolioUrl: String? = null,
    val aiFeedback: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val cleanSkills = skills.map { it.trim() }.filter { it.isNotEmpty() }.take(25)
        val cleanLangs = languages.map { it.trim() }.filter { it.isNotEmpty() }.take(10)
        val base = mutableMapOf<String, Any?>(
            "userId" to userId,
            "fullName" to fullName.take(120).ifBlank { "Forsati User" },
            "headline" to headline.take(160),
            "email" to email.take(160),
            "phone" to phone.take(40),
            "city" to city.take(80),
            "country" to country.take(80),
            "summary" to summary.take(2000),
            "skills" to cleanSkills,
            "experience" to experience.take(3000),
            "education" to education.take(1500),
            "languages" to cleanLangs,
            "portfolioUrl" to portfolioUrl?.take(300)?.takeIf { it.isNotBlank() },
            "aiFeedback" to aiFeedback?.take(4000)?.takeIf { it.isNotBlank() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return base.filterValues { it != null } as Map<String, Any>
    }

    fun toUpdateMap(): Map<String, Any> {
        val cleanSkills = skills.map { it.trim() }.filter { it.isNotEmpty() }.take(25)
        val cleanLangs = languages.map { it.trim() }.filter { it.isNotEmpty() }.take(10)
        val base = mutableMapOf<String, Any?>(
            "fullName" to fullName.take(120).ifBlank { "Forsati User" },
            "headline" to headline.take(160),
            "email" to email.take(160),
            "phone" to phone.take(40),
            "city" to city.take(80),
            "country" to country.take(80),
            "summary" to summary.take(2000),
            "skills" to cleanSkills,
            "experience" to experience.take(3000),
            "education" to education.take(1500),
            "languages" to cleanLangs,
            "portfolioUrl" to portfolioUrl?.take(300)?.takeIf { it.isNotBlank() },
            "aiFeedback" to aiFeedback?.take(4000)?.takeIf { it.isNotBlank() },
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return base.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class OpportunityBookmarkDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val opportunityId: String = "",
    val title: String = "",
    val organization: String = "",
    val category: String = "",
    val opportunityType: String = "",
    val location: String = "",
    val country: String = "",
    val remote: Boolean = false,
    val sourceName: String = "",
    val sourceUrl: String = "",
    val publishedDateText: String = "",
    val salaryOrFunding: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toOpportunity(): Opportunity = Opportunity(
        id = opportunityId,
        title = title,
        organization = organization,
        category = OpportunityCategory.fromRaw(category),
        type = OpportunityType.fromRaw(opportunityType),
        city = location,
        country = country,
        remote = remote,
        description = "$organization • $sourceName",
        sourceName = sourceName,
        sourceUrl = sourceUrl,
        publishedDateText = publishedDateText,
        salaryOrFunding = salaryOrFunding,
        sponsored = false,
        status = OpportunityStatus.APPROVED,
        origin = OriginSource.COMMUNITY_VERIFIED
    )
}

@Keep
@IgnoreExtraProperties
data class UserNotificationDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val opportunityId: String = "",
    val sourceUrl: String = "",
    val read: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VerifiedOpportunityDoc(
    @DocumentId val id: String = "",
    val submittedBy: String = "",
    val title: String = "",
    val organization: String = "",
    val category: String = OpportunityCategory.OTHER.name,
    val opportunityType: String = OpportunityType.JOB.name,
    val city: String = "",
    val country: String = "",
    val remote: Boolean = false,
    val description: String = "",
    val sourceName: String = "",
    val sourceUrl: String = "",
    val publishedDateText: String = "",
    val salaryOrFunding: String? = null,
    val sponsored: Boolean = false,
    val status: String = OpportunityStatus.PENDING.name,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toOpportunity(): Opportunity = Opportunity(
        id = id,
        title = title,
        organization = organization,
        category = OpportunityCategory.fromRaw(category),
        type = OpportunityType.fromRaw(opportunityType),
        city = city,
        country = country,
        remote = remote,
        description = description,
        sourceName = sourceName,
        sourceUrl = sourceUrl,
        publishedDateText = publishedDateText,
        salaryOrFunding = salaryOrFunding,
        sponsored = sponsored,
        status = OpportunityStatus.fromRaw(status),
        origin = OriginSource.COMMUNITY_VERIFIED,
        submittedBy = submittedBy
    )
}

@Keep
@IgnoreExtraProperties
data class JobReportDoc(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val opportunityId: String = "",
    val opportunityTitle: String = "",
    val sourceName: String = "",
    val sourceUrl: String = "",
    val reason: String = ReportReason.FAKE_JOB.name,
    val details: String = "",
    val status: String = ReportStatus.OPEN.name,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)
