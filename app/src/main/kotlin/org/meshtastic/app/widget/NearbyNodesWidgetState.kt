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
package org.meshtastic.app.widget

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import org.koin.core.annotation.Single
import org.meshtastic.core.model.ConnectionState
import org.meshtastic.core.model.Node
import org.meshtastic.core.model.NodeSortOption
import org.meshtastic.core.model.util.toDistanceString
import org.meshtastic.core.repository.AppWidgetUpdater
import org.meshtastic.core.repository.NodeRepository
import org.meshtastic.core.repository.RadioConfigRepository
import org.meshtastic.core.repository.ServiceRepository
import org.meshtastic.proto.Config

data class NearbyNodeWidgetItem(
    val shortName: String,
    val longName: String,
    val distanceText: String?,
    val hopsAway: Int,
    val batteryText: String?,
    val lastHeard: Int,
)

data class NearbyNodesWidgetUiState(
    val connectionState: ConnectionState = ConnectionState.Disconnected,
    val totalOnlineNodes: Int = 0,
    val nodes: List<NearbyNodeWidgetItem> = emptyList(),
)

@Single
class NearbyNodesWidgetStateProvider(
    nodeRepository: NodeRepository,
    radioConfigRepository: RadioConfigRepository,
    serviceRepository: ServiceRepository,
    appWidgetUpdater: AppWidgetUpdater,
) {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    val state: StateFlow<NearbyNodesWidgetUiState> =
        combine(
            serviceRepository.connectionState,
            nodeRepository.ourNodeInfo,
            nodeRepository.getNodes(
                sort = NodeSortOption.DISTANCE,
                includeUnknown = false,
                onlyOnline = true,
            ),
            radioConfigRepository.deviceProfileFlow,
            nodeRepository.onlineNodeCount,
        ) { connectionState, ourNode, nearbyNodes, profile, onlineNodeCount ->
            val distanceUnits =
                Config.DisplayConfig.DisplayUnits.fromValue(profile.config?.display?.units?.value ?: 0)
                    ?: Config.DisplayConfig.DisplayUnits.METRIC
            NearbyNodesWidgetUiState(
                connectionState = connectionState,
                totalOnlineNodes = onlineNodeCount,
                nodes = nearbyNodes.toNearbyNodeWidgetItems(ourNode, distanceUnits),
            )
        }
            .distinctUntilChanged()
            .onEach { appWidgetUpdater.updateAll() }
            .stateIn(scope = scope, started = SharingStarted.Eagerly, initialValue = NearbyNodesWidgetUiState())

    private fun List<Node>.toNearbyNodeWidgetItems(
        ourNode: Node?,
        distanceUnits: Config.DisplayConfig.DisplayUnits,
    ): List<NearbyNodeWidgetItem> =
        asSequence()
            .filterNot { node -> node.num == ourNode?.num }
            .filter { node -> node.validPosition != null || node.hopsAway >= 0 }
            .map { node ->
                NearbyNodeWidgetItem(
                    shortName = node.user.short_name.ifBlank { node.user.id.takeLast(4) },
                    longName = node.user.long_name.ifBlank { node.user.id.takeLast(4) },
                    distanceText = ourNode?.distance(node)?.takeIf { it > 0 }?.toDistanceString(distanceUnits),
                    hopsAway = node.hopsAway,
                    batteryText = node.batteryStr.ifBlank { null },
                    lastHeard = node.lastHeard,
                )
            }
            .take(MAX_NEARBY_NODES)
            .toList()

    private companion object {
        private const val MAX_NEARBY_NODES = 4
    }
}
