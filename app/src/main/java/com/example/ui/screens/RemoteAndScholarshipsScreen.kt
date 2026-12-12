package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppStrings
import com.example.data.model.Opportunity
import com.example.data.model.OpportunityType
import com.example.ui.components.OpportunityCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoteAndScholarshipsScreen(
    allOpportunities: List<Opportunity>,
    bookmarkedIds: Set<String>,
    onSelectOpportunity: (Opportunity) -> Unit,
    onToggleBookmark: (Opportunity, Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(0) }

    val remoteList = remember(allOpportunities) {
        allOpportunities.filter {
            it.remote || it.type == OpportunityType.REMOTE || it.type == OpportunityType.FREELANCE
        }
    }

    val scholarshipsAndTrainingList = remember(allOpportunities) {
        allOpportunities.filter {
            it.type == OpportunityType.SCHOLARSHIP ||
                it.type == OpportunityType.TRAINING ||
                it.type == OpportunityType.INTERNSHIP
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(strings.remoteFreelanceTab) },
                icon = { Icon(Icons.Rounded.LaptopMac, contentDescription = null) },
                modifier = Modifier.testTag("tab_remote_freelance")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(strings.scholarshipsTrainingTab) },
                icon = { Icon(Icons.Rounded.School, contentDescription = null) },
                modifier = Modifier.testTag("tab_scholarships_training")
            )
        }

        val currentItems = if (selectedTab == 0) remoteList else scholarshipsAndTrainingList

        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (selectedTab == 1) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = strings.scholarshipsNotice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }

                items(currentItems, key = { it.id }) { item ->
                    val saved = item.id in bookmarkedIds
                    OpportunityCard(
                        opportunity = item,
                        isBookmarked = saved,
                        onClick = { onSelectOpportunity(item) },
                        onToggleBookmark = { onToggleBookmark(item, saved) }
                    )
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}
