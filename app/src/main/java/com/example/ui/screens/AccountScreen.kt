package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.MeasurementUnit
import com.example.ui.MakaniUiState
import com.example.ui.components.MakaniContextualHeader
import com.example.ui.components.MakaniPrimaryPillButton
import com.example.ui.components.MakaniSecondaryPillButton
import com.example.ui.components.SegmentedPillChip
import com.example.ui.theme.MakaniMonoStyle

@Composable
fun AccountScreen(
    uiState: MakaniUiState,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSelectMeasurementUnit: (MeasurementUnit) -> Unit,
    onOpenReport: () -> Unit,
    onOpenUploadItems: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        MakaniContextualHeader(
            title = stringResource(R.string.account_title),
            subtitle = stringResource(R.string.account_subtitle),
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
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // Summary Stats Row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AccountStatCard(
                            count = uiState.savedProposalsCount,
                            label = stringResource(R.string.account_stats_saved),
                            modifier = Modifier.weight(1f),
                        )
                        AccountStatCard(
                            count = uiState.uploadedItems.size,
                            label = stringResource(R.string.account_stats_items),
                            modifier = Modifier.weight(1f),
                        )
                        AccountStatCard(
                            count = uiState.proposals.size,
                            label = stringResource(R.string.account_stats_proposals),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Dark Mode Toggle Card
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onToggleDarkTheme(!uiState.isDarkTheme) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DarkMode,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.account_dark_mode),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.account_dark_mode_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = uiState.isDarkTheme,
                                onCheckedChange = onToggleDarkTheme,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("dark_mode_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                                ),
                            )
                        }
                    }
                }

                // Measurement Units Selector
                item {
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.secondaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Straighten,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.account_units),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SegmentedPillChip(
                                    label = MeasurementUnit.METRIC.displayName,
                                    selected = uiState.measurementUnit == MeasurementUnit.METRIC,
                                    onClick = { onSelectMeasurementUnit(MeasurementUnit.METRIC) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("unit_metric_chip"),
                                )
                                SegmentedPillChip(
                                    label = MeasurementUnit.IMPERIAL.displayName,
                                    selected = uiState.measurementUnit == MeasurementUnit.IMPERIAL,
                                    onClick = { onSelectMeasurementUnit(MeasurementUnit.IMPERIAL) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("unit_imperial_chip"),
                                )
                            }
                        }
                    }
                }

                // Quick Navigation Shortcuts
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        MakaniPrimaryPillButton(
                            text = stringResource(R.string.outdoor_btn_report),
                            icon = Icons.Outlined.Summarize,
                            onClick = onOpenReport,
                            testTag = "account_open_report_button",
                        )
                        MakaniSecondaryPillButton(
                            text = stringResource(R.string.outdoor_btn_customize),
                            icon = Icons.Outlined.Inventory2,
                            onClick = onOpenUploadItems,
                            testTag = "account_open_upload_button",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountStatCard(
    count: Int,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = count.toString(),
                style = MakaniMonoStyle.copy(fontSize = 20.sp, lineHeight = 26.sp),
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
