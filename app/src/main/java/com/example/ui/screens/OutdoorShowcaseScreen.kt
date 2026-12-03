package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ShowcaseProposal
import com.example.ui.components.BeforeAfterPreviewCard
import com.example.ui.components.MakaniContextualHeader
import com.example.ui.components.MakaniHeaderIconButton
import com.example.ui.components.MakaniPrimaryPillButton
import com.example.ui.components.MakaniSecondaryPillButton
import com.example.ui.components.MatchPillBadge
import com.example.ui.components.SpatialZoneCard
import com.example.ui.components.rememberSpaceMediaCaptureActions

@Composable
fun OutdoorShowcaseScreen(
    proposal: ShowcaseProposal,
    isAfterSelected: Boolean,
    isCustomSpacePhoto: Boolean,
    aiState: com.example.model.AiUiState,
    onAnalyzeOutdoor: () -> Unit,
    onRetryAnalysis: () -> Unit,
    onDismissAiBanner: () -> Unit,
    onBackClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    onTogglePreviewMode: (Boolean) -> Unit,
    onUpdateSpacePhoto: (Uri) -> Unit,
    onResetSpacePhoto: () -> Unit,
    onPermissionDenied: (String) -> Unit,
    onViewReportClick: () -> Unit,
    onCustomizeItemsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val captureActions = rememberSpaceMediaCaptureActions(
        onPhotoSelected = onUpdateSpacePhoto,
        onPermissionDenied = onPermissionDenied,
    )
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        MakaniContextualHeader(
            title = proposal.screenTitle,
            subtitle = proposal.subtitle,
            onBackClick = onBackClick,
            backContentDescription = stringResource(R.string.action_back),
            trailingContent = {
                MakaniHeaderIconButton(
                    icon = if (proposal.isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = stringResource(R.string.action_bookmark_save),
                    onClick = onBookmarkClick,
                    testTag = "outdoor_bookmark_button",
                    isActive = proposal.isBookmarked,
                )
            },
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                // Outdoor Before / After Preview
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = proposal.previewHeading,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            MatchPillBadge(
                                percentage = proposal.matchPercentage,
                                label = proposal.matchLabel,
                            )
                        }

                        BeforeAfterPreviewCard(
                            afterImageUrl = proposal.afterImageUrl,
                            beforeImageUrl = proposal.beforeImageUrl,
                            afterBadgeLabel = proposal.afterBadgeLabel,
                            beforeBadgeLabel = proposal.beforeBadgeLabel,
                            toggleAfterLabel = proposal.toggleAfterLabel,
                            toggleBeforeLabel = proposal.toggleBeforeLabel,
                            isAfterSelected = isAfterSelected,
                            onToggleMode = onTogglePreviewMode,
                            isCustomSpacePhoto = isCustomSpacePhoto,
                            onCaptureSpaceCamera = captureActions.launchCamera,
                            onPickSpaceGallery = captureActions.launchGallery,
                            onResetSpacePhoto = onResetSpacePhoto,
                        )
                    }
                }

                if (aiState !is com.example.model.AiUiState.Idle && aiState !is com.example.model.AiUiState.Success) {
                    item {
                        com.example.ui.components.MakaniAiStatusBanner(
                            aiState = aiState,
                            onRetry = onRetryAnalysis,
                            onDismiss = onDismissAiBanner,
                        )
                    }
                }

                // Outdoor Showcase Specifications
                item {
                    Text(
                        text = proposal.zonesHeading,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                items(proposal.zones, key = { it.id }) { zone ->
                    SpatialZoneCard(zone = zone)
                }

                // Actions
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        MakaniPrimaryPillButton(
                            text = stringResource(R.string.ai_analyze_space_btn),
                            icon = Icons.Outlined.AutoAwesome,
                            onClick = onAnalyzeOutdoor,
                            testTag = "outdoor_analyze_gemini_button",
                        )

                        MakaniSecondaryPillButton(
                            text = stringResource(R.string.outdoor_btn_report),
                            icon = Icons.Outlined.Summarize,
                            onClick = onViewReportClick,
                            testTag = "outdoor_view_report_button",
                        )

                        MakaniSecondaryPillButton(
                            text = stringResource(R.string.outdoor_btn_customize),
                            icon = Icons.Outlined.Inventory2,
                            onClick = onCustomizeItemsClick,
                            testTag = "outdoor_customize_button",
                        )
                    }
                }
            }
        }
    }
}
