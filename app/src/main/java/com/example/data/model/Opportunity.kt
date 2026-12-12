package com.example.data.model

enum class OpportunityCategory(val labelEn: String, val labelAr: String) {
    TECH("Technology & Software", "التقنية والبرمجة"),
    DESIGN("Design & Creative", "التصميم والإبداع"),
    MARKETING("Marketing & Content", "التسويق والمحتوى"),
    BUSINESS("Business & Finance", "الأعمال والإدارة"),
    EDUCATION("Education & Research", "التعليم والأبحاث"),
    ENGINEERING("Engineering", "الهندسة"),
    HEALTH("Healthcare", "الصحة والطب"),
    OTHER("General & Other", "مجالات متنوعة");

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn

    companion object {
        fun fromRaw(raw: String?): OpportunityCategory {
            val normalized = raw.orEmpty().trim().uppercase()
            return entries.firstOrNull { it.name == normalized } ?: when {
                "DEV" in normalized || "SOFTWARE" in normalized || "TECH" in normalized || "DATA" in normalized || Regex("\\bIT\\b").containsMatchIn(normalized) || "QA" in normalized || "CYBER" in normalized -> TECH
                "DESIGN" in normalized || "UX" in normalized || "UI" in normalized || "ART" in normalized -> DESIGN
                "MARKET" in normalized || "SEO" in normalized || "SALES" in normalized || "CONTENT" in normalized -> MARKETING
                "FINANCE" in normalized || "BUSINESS" in normalized || "HR" in normalized || "PRODUCT" in normalized || "OPERATIONS" in normalized -> BUSINESS
                "EDU" in normalized || "TEACH" in normalized || "SCHOLAR" in normalized || "RESEARCH" in normalized -> EDUCATION
                "ENG" in normalized -> ENGINEERING
                "HEALTH" in normalized || "MED" in normalized -> HEALTH
                else -> OTHER
            }
        }
    }
}

enum class OpportunityType(val labelEn: String, val labelAr: String) {
    JOB("Full-Time / On-Site", "وظيفة"),
    REMOTE("Remote Work", "عمل عن بُعد"),
    FREELANCE("Freelance / Contract", "عمل حر / عقد"),
    INTERNSHIP("Internship", "تدريب عملي"),
    SCHOLARSHIP("Scholarship", "منحة دراسية"),
    TRAINING("Training / Course", "دورة تدريبية");

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn

    companion object {
        fun fromRaw(raw: String?): OpportunityType =
            entries.firstOrNull { it.name == raw?.uppercase() } ?: JOB
    }
}

enum class OpportunityStatus {
    PENDING, APPROVED, REJECTED, FLAGGED;

    companion object {
        fun fromRaw(raw: String?): OpportunityStatus =
            entries.firstOrNull { it.name == raw?.uppercase() } ?: PENDING
    }
}

enum class ReportReason(val labelEn: String, val labelAr: String) {
    FAKE_JOB("Fake / Non-existent Job", "وظيفة وهمية غير موجودة"),
    SCAM_FEE("Requests Upfront Payment / Scam", "احتيال أو طلب رسوم مالية"),
    EXPIRED("Expired / Closed Listing", "إعلان منتهي الصلاحية"),
    MISLEADING_SOURCE("Misleading or Broken Source", "مصدر مضلّل أو رابط لا يعمل"),
    OTHER("Other Violation", "مخالفة أخرى");

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn
}

enum class ReportStatus {
    OPEN, REVIEWED, DISMISSED;

    companion object {
        fun fromRaw(raw: String?): ReportStatus =
            entries.firstOrNull { it.name == raw?.uppercase() } ?: OPEN
    }
}

enum class PlanTier(val titleEn: String, val titleAr: String, val priceEn: String, val priceAr: String) {
    FREE("Free Explorer", "الخطة المجانية", "$0 / mo", "مجاناً"),
    PRO_SEEKER("CV Pro & Alerts", "باقة السيرة الاحترافية", "$4.99 / mo", "4.99$ / شهرياً"),
    EMPLOYER_PLUS("Employer Plus", "باقة أصحاب الأعمال", "$29 / mo", "29$ / شهرياً");

    companion object {
        fun fromRaw(raw: String?): PlanTier =
            entries.firstOrNull { it.name == raw?.uppercase() } ?: FREE
    }
}

enum class OriginSource {
    REMOTIVE, ARBEITNOW, THE_MUSE, OFFICIAL_PORTAL, COMMUNITY_VERIFIED
}

data class Opportunity(
    val id: String,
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
    val salaryOrFunding: String? = null,
    val sponsored: Boolean = false,
    val status: OpportunityStatus = OpportunityStatus.APPROVED,
    val origin: OriginSource = OriginSource.COMMUNITY_VERIFIED,
    val submittedBy: String = ""
)
