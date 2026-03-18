/*
 * Copyright (c) 2025-2026 Meshtastic LLC
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
@file:Suppress("MagicNumber")

package org.meshtastic.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.components.CircleIconButton
import androidx.glance.appwidget.components.Scaffold
import androidx.glance.appwidget.components.TitleBar
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.defaultWeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import org.jetbrains.compose.resources.stringResource
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.meshtastic.core.resources.Res
import org.meshtastic.core.resources.connected_count
import org.meshtastic.core.resources.distance
import org.meshtastic.core.resources.hops_away_template
import org.meshtastic.core.resources.nearby_nodes_widget_empty
import org.meshtastic.core.resources.nearby_nodes_widget_empty_hint
import org.meshtastic.core.resources.node_sort_last_heard
import org.meshtastic.core.resources.nodes
import org.meshtastic.core.resources.refresh
import org.meshtastic.core.resources.unknown
import org.meshtastic.core.ui.util.formatAgo

class NearbyNodesWidget :
    GlanceAppWidget(),
    KoinComponent {

    override val sizeMode: SizeMode =
        SizeMode.Responsive(setOf(NearbyNodesWidgetSizes.Small, NearbyNodesWidgetSizes.Medium))
    override val previewSizeMode: androidx.glance.appwidget.PreviewSizeMode =
        SizeMode.Responsive(setOf(NearbyNodesWidgetSizes.Small, NearbyNodesWidgetSizes.Medium))

    private val stateProvider: NearbyNodesWidgetStateProvider by inject()

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val state by stateProvider.state.collectAsState()
            WidgetContent(state)
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        provideContent { WidgetContent(createMockNearbyNodesWidgetState()) }
    }

    @Composable
    private fun WidgetContent(state: NearbyNodesWidgetUiState) {
        GlanceTheme {
            Scaffold(
                titleBar = {
                    TitleBar(
                        startIcon = ImageProvider(org.meshtastic.app.R.drawable.app_icon),
                        title = stringResource(Res.string.nodes),
                        actions = {
                            CircleIconButton(
                                imageProvider = ImageProvider(org.meshtastic.app.R.drawable.ic_refresh),
                                contentDescription = stringResource(Res.string.refresh),
                                onClick = actionStartActivity<org.meshtastic.app.MainActivity>(),
                                backgroundColor = null,
                            )
                        },
                    )
                },
                modifier =
                GlanceModifier.fillMaxSize()
                    .background(ColorProvider(Color(0xFF1E1E1E)))
                    .clickable(actionStartActivity<org.meshtastic.app.MainActivity>()),
            ) {
                if (state.nodes.isEmpty()) {
                    EmptyState()
                } else {
                    NearbyNodesList(state)
                }
            }
        }
    }

    @Composable
    private fun EmptyState() {
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(Res.string.nearby_nodes_widget_empty),
                style =
                    TextStyle(
                        color = ColorProvider(Color.White),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                    ),
            )
            Spacer(GlanceModifier.height(8.dp))
            Text(
                text = stringResource(Res.string.nearby_nodes_widget_empty_hint),
                style = TextStyle(color = ColorProvider(Color(0xFFBDBDBD)), fontSize = 12.sp),
            )
        }
    }

    @Composable
    private fun NearbyNodesList(state: NearbyNodesWidgetUiState) {
        Column(modifier = GlanceModifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = stringResource(Res.string.connected_count, state.totalOnlineNodes.toString()),
                style = TextStyle(color = ColorProvider(Color(0xFFBDBDBD)), fontSize = 12.sp),
                modifier = GlanceModifier.padding(bottom = 8.dp),
            )
            state.nodes.forEachIndexed { index, node ->
                NearbyNodeRow(node)
                if (index != state.nodes.lastIndex) {
                    Spacer(GlanceModifier.height(8.dp))
                }
            }
        }
    }

    @Composable
    private fun NearbyNodeRow(node: NearbyNodeWidgetItem) {
        Column(
            modifier =
                GlanceModifier.fillMaxWidth()
                    .cornerRadius(16.dp)
                    .background(ColorProvider(Color(0x332196F3)))
                    .padding(12.dp),
        ) {
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = node.shortName,
                    style =
                        TextStyle(
                            color = ColorProvider(Color.White),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                    modifier = GlanceModifier.defaultWeight(),
                )
                node.batteryText?.let { battery ->
                    Text(
                        text = battery,
                        style = TextStyle(color = ColorProvider(Color(0xFFB3E5FC)), fontSize = 12.sp),
                    )
                }
            }
            Spacer(GlanceModifier.height(4.dp))
            Text(
                text = node.longName,
                style = TextStyle(color = ColorProvider(Color(0xFFE0E0E0)), fontSize = 12.sp),
                maxLines = 1,
            )
            Spacer(GlanceModifier.height(6.dp))
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${stringResource(Res.string.distance)}: ${node.distanceText ?: node.hopsAwayLabel()}",
                    style = TextStyle(color = ColorProvider(Color.White), fontSize = 12.sp),
                    modifier = GlanceModifier.defaultWeight(),
                )
                Spacer(GlanceModifier.width(8.dp))
                Text(
                    text = "${stringResource(Res.string.node_sort_last_heard)}: ${formatAgo(node.lastHeard)}",
                    style = TextStyle(color = ColorProvider(Color(0xFFBDBDBD)), fontSize = 12.sp),
                )
            }
        }
    }

    @Composable
    private fun NearbyNodeWidgetItem.hopsAwayLabel(): String =
        if (hopsAway >= 0) {
            stringResource(Res.string.hops_away_template, hopsAway)
        } else {
            stringResource(Res.string.unknown)
        }
}

private object NearbyNodesWidgetSizes {
    val Small = DpSize(180.dp, 120.dp)
    val Medium = DpSize(280.dp, 180.dp)
}

internal fun createMockNearbyNodesWidgetState() =
    NearbyNodesWidgetUiState(
        totalOnlineNodes = 7,
        nodes =
            listOf(
                NearbyNodeWidgetItem(
                    shortName = "A1",
                    longName = "Alpha Relay",
                    distanceText = "120 m",
                    hopsAway = 1,
                    batteryText = "92%",
                    lastHeard = 1_742_294_000,
                ),
                NearbyNodeWidgetItem(
                    shortName = "B2",
                    longName = "Trail Sensor",
                    distanceText = "430 m",
                    hopsAway = 2,
                    batteryText = "68%",
                    lastHeard = 1_742_293_700,
                ),
                NearbyNodeWidgetItem(
                    shortName = "C3",
                    longName = "Base Camp",
                    distanceText = "1.2 km",
                    hopsAway = 3,
                    batteryText = null,
                    lastHeard = 1_742_293_400,
                ),
            ),
    )
