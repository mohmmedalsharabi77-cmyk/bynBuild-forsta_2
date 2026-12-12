package com.example

import com.example.data.model.OpportunityCategory
import com.example.data.model.OpportunityType
import com.example.data.model.UserProfileDoc
import com.example.data.model.UserResumeDoc
import com.example.data.remote.OfficialScholarshipDirectory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `category mapping maps software and design keywords accurately`() {
        assertEquals(OpportunityCategory.TECH, OpportunityCategory.fromRaw("Software Development"))
        assertEquals(OpportunityCategory.DESIGN, OpportunityCategory.fromRaw("UI/UX Design"))
        assertEquals(OpportunityCategory.MARKETING, OpportunityCategory.fromRaw("Digital Marketing"))
        assertEquals(OpportunityCategory.OTHER, OpportunityCategory.fromRaw("Unknown Field"))
    }

    @Test
    fun `firestore profile and resume maps omit document id and nulls`() {
        val profile = UserProfileDoc(
            id = "uid_123",
            userId = "uid_123",
            displayName = "Sara",
            email = "sara@example.com",
            bio = null,
            preferredLanguage = "ar"
        ).toCreateMap()
        assertFalse(profile.containsKey("id"))
        assertFalse(profile.containsKey("bio"))
        assertEquals("FREE", profile["planTier"])

        val resume = UserResumeDoc(
            id = "primary",
            userId = "uid_123",
            fullName = "Sara Ali",
            skills = listOf("Kotlin", " ", "Compose"),
            portfolioUrl = null
        ).toCreateMap()
        assertFalse(resume.containsKey("id"))
        assertFalse(resume.containsKey("portfolioUrl"))
        assertEquals(listOf("Kotlin", "Compose"), resume["skills"])
    }

    @Test
    fun `official scholarship portals always provide https urls and source names`() {
        val portalsEn = OfficialScholarshipDirectory.getOfficialPortals(isArabic = false)
        val portalsAr = OfficialScholarshipDirectory.getOfficialPortals(isArabic = true)
        assertTrue(portalsEn.isNotEmpty())
        assertEquals(portalsEn.size, portalsAr.size)
        portalsEn.forEach { opp ->
            assertTrue(opp.sourceUrl.startsWith("https://"))
            assertTrue(opp.sourceName.isNotBlank())
            assertTrue(opp.publishedDateText.isNotBlank())
            assertTrue(
                opp.type == OpportunityType.SCHOLARSHIP || opp.type == OpportunityType.TRAINING
            )
        }
    }
}
