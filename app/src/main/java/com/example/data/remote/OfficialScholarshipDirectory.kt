package com.example.data.remote

import com.example.data.model.Opportunity
import com.example.data.model.OpportunityCategory
import com.example.data.model.OpportunityStatus
import com.example.data.model.OpportunityType
import com.example.data.model.OriginSource

/**
 * Strictly factual directory of real, official scholarship & training portals.
 * Never fabricates deadlines, fake funding figures, or unverified offers;
 * links directly to the official HTTPS portal so applicants verify active cycles.
 */
object OfficialScholarshipDirectory {
    fun getOfficialPortals(isArabic: Boolean): List<Opportunity> = listOf(
        Opportunity(
            id = "official_chevening",
            title = if (isArabic) "بوابة منح تشيفنينغ البريطانية (Chevening)" else "Chevening UK Government Scholarships Portal",
            organization = if (isArabic) "الحكومة البريطانية (FCDO)" else "UK Foreign, Commonwealth & Development Office",
            category = OpportunityCategory.EDUCATION,
            type = OpportunityType.SCHOLARSHIP,
            city = "London",
            country = if (isArabic) "المملكة المتحدة" else "United Kingdom",
            remote = false,
            description = if (isArabic) {
                "البوابة الرسمية لمنح تشيفنينغ للدراسات العليا (الماجستير) في الجامعات البريطانية. راجع البوابة الرسمية للاطلاع على مواعيد التقديم وشروط الدولة."
            } else {
                "Official portal for Chevening postgraduate Master's scholarships across UK universities. Visit the official site for current application windows and country eligibility."
            },
            sourceName = "Chevening Official",
            sourceUrl = "https://www.chevening.org/scholarships/",
            publishedDateText = if (isArabic) "برنامج سنوي رسمي" else "Official Annual Portal",
            salaryOrFunding = if (isArabic) "حسب شروط البوابة الرسمية" else "Per official portal guidelines",
            origin = OriginSource.OFFICIAL_PORTAL,
            status = OpportunityStatus.APPROVED
        ),
        Opportunity(
            id = "official_daad",
            title = if (isArabic) "قاعدة بيانات منح DAAD الألمانية" else "DAAD Germany Scholarship Database",
            organization = if (isArabic) "الهيئة الألمانية للتبادل الثقافي (DAAD)" else "German Academic Exchange Service (DAAD)",
            category = OpportunityCategory.EDUCATION,
            type = OpportunityType.SCHOLARSHIP,
            city = "Bonn / Berlin",
            country = if (isArabic) "ألمانيا" else "Germany",
            remote = false,
            description = if (isArabic) {
                "دليل المنح الرسمي للدارسين والباحثين الدوليين الراغبين في الدراسة أو البحث العلمي في ألمانيا حسب التخصص والدرجة العلمية."
            } else {
                "Official German scholarship directory for international students, graduates, and researchers across all academic disciplines."
            },
            sourceName = "DAAD Official",
            sourceUrl = "https://www2.daad.de/deutschland/stipendium/datenbank/en/21148-scholarship-database/",
            publishedDateText = if (isArabic) "قاعدة رسمية محدّثة" else "Official Live Directory",
            salaryOrFunding = if (isArabic) "حسب البرنامج الرسمي" else "Varies by DAAD program",
            origin = OriginSource.OFFICIAL_PORTAL,
            status = OpportunityStatus.APPROVED
        ),
        Opportunity(
            id = "official_erasmus",
            title = if (isArabic) "فهرس منح إيراسموس موندوس الأوروبية" else "Erasmus Mundus Joint Masters Catalogue",
            organization = if (isArabic) "المفوضية الأوروبية" else "European Commission (EACEA)",
            category = OpportunityCategory.EDUCATION,
            type = OpportunityType.SCHOLARSHIP,
            city = "EU Universities",
            country = if (isArabic) "الاتحاد الأوروبي" else "European Union",
            remote = false,
            description = if (isArabic) {
                "الفهرس الرسمي لبرامج الماجستير المشتركة والمنح الدراسية الأوروبية في عدة جامعات داخل أوروبا."
            } else {
                "Official catalogue of Erasmus Mundus Joint Master degrees and EU-funded study programs."
            },
            sourceName = "European Commission",
            sourceUrl = "https://www.eacea.ec.europa.eu/scholarships/erasmus-mundus-catalogue_en",
            publishedDateText = if (isArabic) "فهرس رسمي سنوي" else "Official Catalogue",
            salaryOrFunding = if (isArabic) "حسب كل برنامج" else "See program catalogue",
            origin = OriginSource.OFFICIAL_PORTAL,
            status = OpportunityStatus.APPROVED
        ),
        Opportunity(
            id = "official_fulbright",
            title = if (isArabic) "برنامج فولبرايت للطلاب الدوليين" else "Fulbright Foreign Student Program",
            organization = "Fulbright Program",
            category = OpportunityCategory.EDUCATION,
            type = OpportunityType.SCHOLARSHIP,
            city = "Multiple Campuses",
            country = if (isArabic) "الولايات المتحدة" else "United States",
            remote = false,
            description = if (isArabic) {
                "البوابة الرسمية لبرنامج فولبرايت للدراسات العليا والبحث العلمي؛ يحدد كل مكتب محلي أو سفارة مواعيد الدورة الحالية."
            } else {
                "Official portal for graduate study and research in the US; deadlines and eligibility are set per country commission."
            },
            sourceName = "Fulbright Official",
            sourceUrl = "https://foreign.fulbrightonline.org/",
            publishedDateText = if (isArabic) "بوابة رسمية سنوية" else "Official Annual Portal",
            salaryOrFunding = if (isArabic) "حسب اللجنة المحلية" else "Per country commission",
            origin = OriginSource.OFFICIAL_PORTAL,
            status = OpportunityStatus.APPROVED
        ),
        Opportunity(
            id = "official_google_certs",
            title = if (isArabic) "شهادات Google المهنية والتدريب العملي" else "Google Career Certificates",
            organization = "Grow with Google",
            category = OpportunityCategory.TECH,
            type = OpportunityType.TRAINING,
            city = "Online",
            country = if (isArabic) "عالمي (عن بُعد)" else "Worldwide",
            remote = true,
            description = if (isArabic) {
                "مسارات تدريبية مهنية رسمية في تحليل البيانات، الأمن السيبراني، تصميم UX، إدارة المشاريع، وتكنولوجيا المعلومات."
            } else {
                "Official self-paced career training in Data Analytics, Cybersecurity, UX Design, Project Management, and IT Support."
            },
            sourceName = "Grow with Google",
            sourceUrl = "https://grow.google/certificates/",
            publishedDateText = if (isArabic) "مسار متاح باستمرار" else "Ongoing Official Track",
            salaryOrFunding = if (isArabic) "برامج تدريب وشهادات" else "Professional Certificate",
            origin = OriginSource.OFFICIAL_PORTAL,
            status = OpportunityStatus.APPROVED
        ),
        Opportunity(
            id = "official_edx",
            title = if (isArabic) "دورات جامعية مفتوحة عبر منصة edX" else "edX Open University Courses",
            organization = "edX",
            category = OpportunityCategory.EDUCATION,
            type = OpportunityType.TRAINING,
            city = "Online",
            country = if (isArabic) "عالمي (عن بُعد)" else "Worldwide",
            remote = true,
            description = if (isArabic) {
                "بوابة الدورات المفتوحة من الجامعات العالمية في علوم الحاسب والأعمال واللغات مع خيار التعلّم المجاني."
            } else {
                "Official university course catalogue across Computer Science, Business, Engineering, and Languages with free audit options."
            },
            sourceName = "edX Official",
            sourceUrl = "https://www.edx.org/",
            publishedDateText = if (isArabic) "منصة رسمية مفتوحة" else "Official Open Platform",
            salaryOrFunding = if (isArabic) "متابعة مجانية متاحة" else "Free Audit Available",
            origin = OriginSource.OFFICIAL_PORTAL,
            status = OpportunityStatus.APPROVED
        )
    )
}
