package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.LocalAppStrings
import com.example.core.UiState
import com.example.data.model.PlanTier
import com.example.data.model.UserProfileDoc
import com.example.data.model.UserResumeDoc
import com.example.ui.AiStreamState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CvStudioScreen(
    userProfileState: UiState<UserProfileDoc?>,
    resumeState: UiState<UserResumeDoc?>,
    cvAiState: AiStreamState,
    defaultEmail: String,
    defaultName: String,
    onSaveProfileAndCv: (
        fullName: String,
        headline: String,
        email: String,
        phone: String,
        city: String,
        country: String,
        specialization: String,
        summary: String,
        skillsCsv: String,
        experience: String,
        education: String,
        languagesCsv: String,
        portfolioUrl: String
    ) -> Unit,
    onRunAiReview: (UserResumeDoc) -> Unit,
    onSelectPlan: (PlanTier) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }

    val profile = (userProfileState as? UiState.Success)?.data
    val savedResume = (resumeState as? UiState.Success)?.data
    val activePlan = PlanTier.fromRaw(profile?.planTier)

    var fullName by remember { mutableStateOf("") }
    var headline by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("") }
    var specialization by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var skillsCsv by remember { mutableStateOf("") }
    var experience by remember { mutableStateOf("") }
    var education by remember { mutableStateOf("") }
    var languagesCsv by remember { mutableStateOf("") }
    var portfolioUrl by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(savedResume, profile) {
        if (fullName.isBlank()) {
            fullName = savedResume?.fullName?.ifBlank { profile?.displayName ?: defaultName }
                ?: profile?.displayName?.ifBlank { defaultName }
                ?: defaultName
        }
        if (email.isBlank()) {
            email = savedResume?.email?.ifBlank { profile?.email ?: defaultEmail }
                ?: profile?.email?.ifBlank { defaultEmail }
                ?: defaultEmail
        }
        if (headline.isBlank() && savedResume != null) headline = savedResume.headline
        if (phone.isBlank() && savedResume != null) phone = savedResume.phone
        if (city.isBlank()) city = savedResume?.city?.ifBlank { profile?.city.orEmpty() } ?: profile?.city.orEmpty()
        if (country.isBlank()) country = savedResume?.country?.ifBlank { profile?.country.orEmpty() } ?: profile?.country.orEmpty()
        if (specialization.isBlank() && profile != null) specialization = profile.specialization
        if (summary.isBlank() && savedResume != null) summary = savedResume.summary
        if (skillsCsv.isBlank() && savedResume != null) skillsCsv = savedResume.skills.joinToString(", ")
        if (experience.isBlank() && savedResume != null) experience = savedResume.experience
        if (education.isBlank() && savedResume != null) education = savedResume.education
        if (languagesCsv.isBlank() && savedResume != null) languagesCsv = savedResume.languages.joinToString(", ")
        if (portfolioUrl.isBlank() && savedResume != null) portfolioUrl = savedResume.portfolioUrl.orEmpty()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(strings.cvProfileTab) },
                icon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                modifier = Modifier.testTag("tab_cv_profile")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(strings.cvAiServicesTab) },
                icon = { Icon(Icons.Rounded.WorkspacePremium, contentDescription = null) },
                modifier = Modifier.testTag("tab_cv_services")
            )
        }

        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (selectedTab == 0) {
                    item {
                        Image(
                            painter = painterResource(id = R.drawable.img_cv_studio),
                            contentDescription = strings.cvProfileTab,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(145.dp)
                                .clip(RoundedCornerShape(20.dp))
                        )
                    }

                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedTextField(
                                    value = fullName,
                                    onValueChange = { fullName = it; formError = null },
                                    label = { Text(strings.fullName) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("cv_full_name")
                                )
                                OutlinedTextField(
                                    value = headline,
                                    onValueChange = { headline = it },
                                    label = { Text(strings.headline) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = specialization,
                                    onValueChange = { specialization = it },
                                    label = { Text(strings.specialization) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = city,
                                        onValueChange = { city = it },
                                        label = { Text(strings.city) },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = country,
                                        onValueChange = { country = it },
                                        label = { Text(strings.country) },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = email,
                                        onValueChange = { email = it },
                                        label = { Text(strings.email) },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = phone,
                                        onValueChange = { phone = it },
                                        label = { Text(strings.phone) },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                OutlinedTextField(
                                    value = summary,
                                    onValueChange = { summary = it },
                                    label = { Text(strings.summary) },
                                    minLines = 3,
                                    maxLines = 5,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = skillsCsv,
                                    onValueChange = { skillsCsv = it },
                                    label = { Text(strings.skillsHint) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = experience,
                                    onValueChange = { experience = it },
                                    label = { Text(strings.experience) },
                                    minLines = 3,
                                    maxLines = 6,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = education,
                                    onValueChange = { education = it },
                                    label = { Text(strings.education) },
                                    minLines = 2,
                                    maxLines = 4,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = languagesCsv,
                                    onValueChange = { languagesCsv = it },
                                    label = { Text(strings.languagesHint) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = portfolioUrl,
                                    onValueChange = { portfolioUrl = it },
                                    label = { Text(strings.portfolioUrl) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                if (formError != null) {
                                    Text(
                                        text = formError.orEmpty(),
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }

                                Button(
                                    onClick = {
                                        if (fullName.trim().isEmpty()) {
                                            formError = strings.fieldRequiredError
                                        } else {
                                            onSaveProfileAndCv(
                                                fullName, headline, email, phone, city, country,
                                                specialization, summary, skillsCsv, experience,
                                                education, languagesCsv, portfolioUrl
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("save_cv_button")
                                ) {
                                    Icon(Icons.Rounded.Save, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(strings.saveProfileAndCv)
                                }
                            }
                        }
                    }
                } else {
                    // AI CV Improvement Card
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            ),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = strings.aiCvReviewTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = strings.aiCvReviewDesc,
                                    style = MaterialTheme.typography.bodyMedium
                                )

                                val currentDraft = UserResumeDoc(
                                    fullName = fullName.ifBlank { defaultName },
                                    headline = headline,
                                    email = email.ifBlank { defaultEmail },
                                    phone = phone,
                                    city = city,
                                    country = country,
                                    summary = summary,
                                    skills = skillsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                                    experience = experience,
                                    education = education,
                                    languages = languagesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                                )

                                Button(
                                    onClick = { onRunAiReview(currentDraft) },
                                    enabled = cvAiState !is AiStreamState.Loading && cvAiState !is AiStreamState.Streaming,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("run_ai_cv_review_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    if (cvAiState is AiStreamState.Loading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Text(strings.runAiCvReview)
                                }

                                when (cvAiState) {
                                    is AiStreamState.Streaming -> {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface,
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text(
                                                text = cvAiState.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.padding(14.dp)
                                            )
                                        }
                                    }
                                    is AiStreamState.Success -> {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surface,
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text(
                                                text = cvAiState.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.padding(14.dp)
                                            )
                                        }
                                    }
                                    is AiStreamState.Error -> {
                                        Surface(
                                            color = MaterialTheme.colorScheme.errorContainer,
                                            shape = RoundedCornerShape(14.dp)
                                        ) {
                                            Text(
                                                text = cvAiState.message,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }
                                    else -> {
                                        val previous = savedResume?.aiFeedback
                                        if (!previous.isNullOrBlank()) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.surface,
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                Text(
                                                    text = previous,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    modifier = Modifier.padding(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Monetization / Subscriptions & Employer Services
                    item {
                        Text(
                            text = strings.plansAndServicesTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    items(PlanTier.entries.size) { index ->
                        val tier = PlanTier.entries[index]
                        val isActive = activePlan == tier
                        val perks = when (tier) {
                            PlanTier.FREE -> if (strings.isArabic) {
                                "تصفح الوظائف والمنح، حفظ المفضلة، وإنشاء سيرة ذاتية أساسية."
                            } else {
                                "Browse verified jobs & scholarships, save favorites, and build a core CV."
                            }
                            PlanTier.PRO_SEEKER -> if (strings.isArabic) {
                                "تجربة خالية من الإعلانات + تحسين متقدم للسيرة الذاتية + أولوية تنبيهات الفرص."
                            } else {
                                "Ad-free browsing + priority ATS CV improvement + instant matched job alerts."
                            }
                            PlanTier.EMPLOYER_PLUS -> if (strings.isArabic) {
                                "نشر إعلانات وظائف مميزة ومدفوعة للشركات + لوحة متابعة الفرص المعتمدة."
                            } else {
                                "Promoted sponsored employer job posts + verified hiring visibility."
                            }
                        }

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(
                                width = if (isActive) 2.dp else 1.dp,
                                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            ),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (strings.isArabic) tier.titleAr else tier.titleEn,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (strings.isArabic) tier.priceAr else tier.priceEn,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = perks,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isActive) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = strings.activePlanLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { onSelectPlan(tier) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(strings.activatePlan)
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}
