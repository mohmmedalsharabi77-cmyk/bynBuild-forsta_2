package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppPreferences
import com.example.core.LocalAppStrings
import com.example.core.ThemeMode
import com.example.core.UiState
import com.example.data.model.JobReportDoc
import com.example.data.model.OpportunityCategory
import com.example.data.model.OpportunityStatus
import com.example.data.model.OpportunityType
import com.example.data.model.ReportStatus
import com.example.data.model.VerifiedOpportunityDoc
import com.example.data.repository.NewOpportunityInput

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsAndAdminScreen(
    userEmail: String,
    isAdmin: Boolean,
    prefs: AppPreferences,
    adminOpportunitiesState: UiState<List<VerifiedOpportunityDoc>>,
    reportsState: UiState<List<JobReportDoc>>,
    onSetLanguage: (String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetLargeText: (Boolean) -> Unit,
    onSetAlertsEnabled: (Boolean) -> Unit,
    onSubmitOpportunity: (NewOpportunityInput, () -> Unit) -> Unit,
    onModerateOpportunity: (String, OpportunityStatus, Boolean) -> Unit,
    onUpdateReportStatus: (String, ReportStatus) -> Unit,
    onDeleteAccount: () -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    var showSubmitDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var adminTab by remember { mutableIntStateOf(0) }

    val adminOpportunities = (adminOpportunitiesState as? UiState.Success)?.data.orEmpty()
    val reports = (reportsState as? UiState.Success)?.data.orEmpty()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Account Header Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = userEmail.ifBlank { strings.appName },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showSubmitDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("open_submit_opportunity_button")
                            ) {
                                Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.submitOpportunityTitle, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.signOut)
                            }
                        }
                    }
                }
            }

            // Localization, Theme & Accessibility
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.languageTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = prefs.language == "ar",
                                onClick = { onSetLanguage("ar") },
                                label = { Text("العربية (RTL)") },
                                modifier = Modifier.testTag("lang_ar_chip")
                            )
                            FilterChip(
                                selected = prefs.language == "en",
                                onClick = { onSetLanguage("en") },
                                label = { Text("English (LTR)") },
                                modifier = Modifier.testTag("lang_en_chip")
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.themeTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = prefs.themeMode == ThemeMode.SYSTEM,
                                onClick = { onSetThemeMode(ThemeMode.SYSTEM) },
                                label = { Text(strings.themeSystem) }
                            )
                            FilterChip(
                                selected = prefs.themeMode == ThemeMode.LIGHT,
                                onClick = { onSetThemeMode(ThemeMode.LIGHT) },
                                label = { Text(strings.themeLight) }
                            )
                            FilterChip(
                                selected = prefs.themeMode == ThemeMode.DARK,
                                onClick = { onSetThemeMode(ThemeMode.DARK) },
                                label = { Text(strings.themeDark) }
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.largeFontTitle, style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = prefs.largeText, onCheckedChange = onSetLargeText)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(strings.alertsToggleTitle, style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = prefs.alertsEnabled, onCheckedChange = onSetAlertsEnabled)
                        }
                    }
                }
            }

            // Admin Moderation Console (for verified admins) + Reports History
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.adminConsoleTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = if (isAdmin) strings.adminConsoleSubtitle else strings.adminOnlyHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (isAdmin) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = adminTab == 0,
                                    onClick = { adminTab = 0 },
                                    label = { Text("${strings.pendingTab} (${adminOpportunities.size})") }
                                )
                                FilterChip(
                                    selected = adminTab == 1,
                                    onClick = { adminTab = 1 },
                                    label = { Text("${strings.reportsTab} (${reports.size})") }
                                )
                            }

                            if (adminTab == 0) {
                                adminOpportunities.take(15).forEach { doc ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(doc.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = "${doc.organization} • ${doc.sourceName} • ${doc.status}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Button(
                                                    onClick = {
                                                        onModerateOpportunity(doc.id, OpportunityStatus.APPROVED, doc.sponsored)
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(strings.approve, style = MaterialTheme.typography.labelSmall)
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        onModerateOpportunity(doc.id, OpportunityStatus.REJECTED, false)
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(strings.reject, style = MaterialTheme.typography.labelSmall)
                                                }
                                                FilterChip(
                                                    selected = doc.sponsored,
                                                    onClick = {
                                                        onModerateOpportunity(
                                                            doc.id,
                                                            OpportunityStatus.fromRaw(doc.status),
                                                            !doc.sponsored
                                                        )
                                                    },
                                                    leadingIcon = { Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                                    label = { Text(strings.toggleSponsored, style = MaterialTheme.typography.labelSmall) }
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                reports.take(15).forEach { rep ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(rep.opportunityTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = "${rep.reason} • ${rep.status}\n${rep.details}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = { onUpdateReportStatus(rep.id, ReportStatus.REVIEWED) },
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                                ) {
                                                    Text(strings.markReviewed, style = MaterialTheme.typography.labelSmall)
                                                }
                                                OutlinedButton(
                                                    onClick = { onUpdateReportStatus(rep.id, ReportStatus.DISMISSED) },
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                                ) {
                                                    Text(strings.dismissReport, style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Privacy Policy & Account Deletion (Play Store Compliance)
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showPrivacyDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Policy, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.viewPrivacyPolicy)
                        }
                        OutlinedButton(
                            onClick = { showDeleteDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("delete_account_button")
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.deleteAccountBtn)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showSubmitDialog) {
        SubmitOpportunityDialog(
            isAdmin = isAdmin,
            onDismiss = { showSubmitDialog = false },
            onSubmit = { input ->
                onSubmitOpportunity(input) { showSubmitDialog = false }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(strings.privacyPolicyTitle) },
            text = {
                Text(
                    text = if (strings.isArabic) {
                        "يحترم تطبيق فرصتي خصوصيتك:\n" +
                            "• المصادقة عبر حساب Google تتم عبر Credential Manager دون تخزين كلمات مرور.\n" +
                            "• ملفك الشخصي وسيرتك الذاتية والمفضلة معزولة في قاعدة بيانات Firestore ومحمية بقواعد وصول صارمة لصاحب الحساب فقط.\n" +
                            "• جميع الاتصالات مع واجهات الوظائف الرسمية مشفّرة عبر HTTPS.\n" +
                            "• يمكنك حذف حسابك وكافة بياناتك السحابية في أي وقت من الإعدادات."
                    } else {
                        "Forsati respects your privacy and data safety:\n" +
                            "• Authentication uses Google Sign-In via Android Credential Manager.\n" +
                            "• Your profile, CV, bookmarks, and alerts are strictly isolated to your UID in Firestore.\n" +
                            "• All live opportunity feeds communicate exclusively over HTTPS.\n" +
                            "• You can permanently delete your account data at any time from Settings."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(onClick = { showPrivacyDialog = false }) {
                    Text(strings.close)
                }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(strings.deleteAccountTitle) },
            text = { Text(strings.deleteAccountConfirm) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(strings.deleteAccountBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubmitOpportunityDialog(
    isAdmin: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (NewOpportunityInput) -> Unit
) {
    val strings = LocalAppStrings.current
    var title by remember { mutableStateOf("") }
    var org by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(OpportunityCategory.TECH) }
    var type by remember { mutableStateOf(OpportunityType.JOB) }
    var city by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("") }
    var remote by remember { mutableStateOf(false) }
    var description by remember { mutableStateOf("") }
    var sourceName by remember { mutableStateOf("") }
    var sourceUrl by remember { mutableStateOf("https://") }
    var publishedDateText by remember { mutableStateOf("2026-12-11") }
    var salaryOrFunding by remember { mutableStateOf("") }
    var sponsored by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.submitOpportunityTitle) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(strings.submitOpportunitySubtitle, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(strings.oppTitleLabel) }, singleLine = true)
                OutlinedTextField(value = org, onValueChange = { org = it }, label = { Text(strings.orgLabel) }, singleLine = true)

                Text(strings.typeLabel, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OpportunityType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(t.label(strings.isArabic), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Text(strings.categoryLabel, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OpportunityCategory.entries.forEach { c ->
                        FilterChip(
                            selected = category == c,
                            onClick = { category = c },
                            label = { Text(c.label(strings.isArabic), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text(strings.city) }, singleLine = true)
                OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text(strings.country) }, singleLine = true)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.remoteBadge)
                    Switch(checked = remote, onCheckedChange = { remote = it })
                }
                OutlinedTextField(value = sourceName, onValueChange = { sourceName = it }, label = { Text(strings.sourceNameLabel) }, singleLine = true)
                OutlinedTextField(value = sourceUrl, onValueChange = { sourceUrl = it }, label = { Text(strings.sourceUrlLabel) }, singleLine = true)
                OutlinedTextField(value = publishedDateText, onValueChange = { publishedDateText = it }, label = { Text(strings.publishedDateLabel) }, singleLine = true)
                OutlinedTextField(value = salaryOrFunding, onValueChange = { salaryOrFunding = it }, label = { Text(strings.salaryFundingLabel) }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text(strings.descriptionLabel) }, minLines = 3)

                if (isAdmin) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.sponsoredBadge)
                        Switch(checked = sponsored, onCheckedChange = { sponsored = it })
                    }
                }

                if (errorMsg != null) {
                    Text(errorMsg.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        title.trim().length < 3 || org.trim().length < 2 || country.trim().length < 2 ||
                            description.trim().length < 10 || sourceName.trim().length < 2 || publishedDateText.trim().length < 4 -> {
                            errorMsg = strings.fieldRequiredError
                        }
                        !sourceUrl.trim().startsWith("https://") -> {
                            errorMsg = strings.urlHttpsError
                        }
                        else -> {
                            onSubmit(
                                NewOpportunityInput(
                                    title = title,
                                    organization = org,
                                    category = category,
                                    type = type,
                                    city = city,
                                    country = country,
                                    remote = remote,
                                    description = description,
                                    sourceName = sourceName,
                                    sourceUrl = sourceUrl,
                                    publishedDateText = publishedDateText,
                                    salaryOrFunding = salaryOrFunding.takeIf { it.isNotBlank() },
                                    sponsored = sponsored
                                )
                            )
                        }
                    }
                }
            ) {
                Text(strings.submitButton)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
