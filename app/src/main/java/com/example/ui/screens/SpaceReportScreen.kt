package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.ImplementationStep
import com.example.model.MeasurementUnit
import com.example.model.ProposalType
import com.example.model.ShowcaseProposal
import com.example.ui.MakaniUiState
import com.example.ui.components.MakaniContextualHeader
import com.example.ui.components.MakaniHeaderIconButton
import com.example.ui.components.makaniHeroCardBrush
import com.example.ui.theme.MakaniMonoStyle

@Composable
fun SpaceReportScreen(
    uiState: MakaniUiState,
    onBackClick: () -> Unit,
    onShareClick: () -> Unit,
    onProposalClick: (ShowcaseProposal) -> Unit,
    onToggleStep: (String) -> Unit,
    onRefreshAnalysis: () -> Unit,
    onRetryAnalysis: () -> Unit,
    onDismissAiBanner: () -> Unit,
    onOpenAdvisor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val areaText = uiState.reportAreaEstimate
    val unitsCount = "${uiState.uploadedItems.size} قطع"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        MakaniContextualHeader(
            title = stringResource(R.string.report_title),
            subtitle = stringResource(R.string.report_subtitle),
            onBackClick = onBackClick,
            backContentDescription = stringResource(R.string.action_back),
            trailingContent = {
                MakaniHeaderIconButton(
                    icon = Icons.Outlined.Share,
                    contentDescription = stringResource(R.string.action_share_report),
                    onClick = onShareClick,
                    testTag = "share_report_button",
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
                // Executive Recommendation Hero Card
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hero_recommendation_card"),
                        shape = RoundedCornerShape(24.dp),
                        color = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        shadowElevation = 4.dp,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(makaniHeroCardBrush()),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.tertiaryContainer)
                                            .padding(horizontal = 12.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Verified,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = stringResource(R.string.report_top_badge),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        )
                                    }
                                    Text(
                                        text = "${uiState.reportMatchPercentage}%",
                                        style = MakaniMonoStyle.copy(fontSize = 20.sp, lineHeight = 28.sp),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = uiState.reportHeroTitle,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    Text(
                                        text = uiState.reportHeroDescription,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                                    )
                                }

                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = Color.White.copy(alpha = 0.2f),
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White.copy(alpha = 0.12f))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    HeroMetricColumn(
                                        label = stringResource(R.string.report_metric_area_label),
                                        value = areaText,
                                        modifier = Modifier.weight(1f),
                                    )
                                    HeroMetricColumn(
                                        label = stringResource(R.string.report_metric_efficiency_label),
                                        value = "${uiState.reportEfficiencyPercentage}%",
                                        modifier = Modifier.weight(1f),
                                    )
                                    HeroMetricColumn(
                                        label = stringResource(R.string.report_metric_units_label),
                                        value = unitsCount,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }

                // Gemini Refresh & Advisor Actions + Status Banner
                item {
                    val isAnalyzing = uiState.aiAnalysisState is com.example.model.AiUiState.Loading ||
                        uiState.aiAnalysisState is com.example.model.AiUiState.Streaming
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        com.example.ui.components.MakaniAiStatusBanner(
                            aiState = uiState.aiAnalysisState,
                            onRetry = onRetryAnalysis,
                            onDismiss = onDismissAiBanner,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            androidx.compose.material3.Button(
                                onClick = onRefreshAnalysis,
                                enabled = !isAnalyzing,
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("report_refresh_gemini_button"),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.ai_refresh_report_btn),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            androidx.compose.material3.OutlinedButton(
                                onClick = onOpenAdvisor,
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("report_open_advisor_button"),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.ai_advisor_open_btn),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Ranked Comparison of Options
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.report_comparison_heading),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.report_options_count, uiState.proposals.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            uiState.proposals.forEachIndexed { index, proposal ->
                                RankedProposalCard(
                                    proposal = proposal,
                                    isTopRank = index == 0,
                                    onClick = { onProposalClick(proposal) },
                                    modifier = Modifier.testTag("rank_card_${proposal.id}"),
                                )
                            }
                        }
                    }
                }

                // Actionable Implementation Steps
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.report_steps_heading),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                uiState.implementationSteps.forEach { step ->
                                    ImplementationStepRow(
                                        step = step,
                                        onToggle = { onToggleStep(step.id) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMetricColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f),
        )
        Text(
            text = value,
            style = MakaniMonoStyle.copy(fontSize = 16.sp, lineHeight = 24.sp),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun RankedProposalCard(
    proposal: ShowcaseProposal,
    isTopRank: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val borderColor = if (isTopRank) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val borderWidth = if (isTopRank) 2.dp else 1.dp
    val scoreColor = when (proposal.type) {
        ProposalType.INDOOR_SHOWCASE -> MaterialTheme.colorScheme.primary
        ProposalType.OUTDOOR_SHOWCASE -> MaterialTheme.colorScheme.secondary
        ProposalType.HOME_OFFICE -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(borderWidth, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AsyncImage(
                model = proposal.afterImageUrl,
                contentDescription = proposal.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = proposal.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${proposal.matchPercentage}%",
                        style = MakaniMonoStyle,
                        color = scoreColor,
                    )
                }
                Text(
                    text = proposal.shortDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ImplementationStepRow(
    step: ImplementationStep,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 2.dp)
            .testTag("step_row_${step.id}"),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = if (step.isCompleted) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = if (step.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp),
        )
        Text(
            text = step.text,
            style = MaterialTheme.typography.bodyMedium.copy(
                textDecoration = if (step.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
            ),
            color = if (step.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}
