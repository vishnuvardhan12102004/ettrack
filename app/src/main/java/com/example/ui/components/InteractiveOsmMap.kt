package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.PlaceItem
import com.example.model.TripStop
import com.example.ui.theme.LocalGlassTokens
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sinh
import kotlin.math.tan

private const val TILE_SIZE_PX = 256.0

private fun latLonToWorldPx(lat: Double, lon: Double, zoom: Int): Pair<Double, Double> {
    val safeLat = lat.coerceIn(-85.0511, 85.0511)
    val scale = 2.0.pow(zoom) * TILE_SIZE_PX
    val x = ((lon + 180.0) / 360.0) * scale
    val rad = Math.toRadians(safeLat)
    val y = (1.0 - ln(tan(rad) + 1.0 / cos(rad)) / PI) / 2.0 * scale
    return x to y
}

private fun worldPxToLatLon(wx: Double, wy: Double, zoom: Int): Pair<Double, Double> {
    val scale = 2.0.pow(zoom) * TILE_SIZE_PX
    val lon = ((wx / scale) * 360.0 - 180.0).coerceIn(-180.0, 180.0)
    val n = PI - (2.0 * PI * wy) / scale
    val lat = Math.toDegrees(atan(sinh(n))).coerceIn(-85.0511, 85.0511)
    return lat to lon
}

@Composable
fun InteractiveOsmMap(
    centerLat: Double,
    centerLon: Double,
    initialZoom: Int = 13,
    places: List<PlaceItem> = emptyList(),
    selectedPlaceId: String? = null,
    routeStops: List<TripStop> = emptyList(),
    onPlaceClick: (PlaceItem) -> Unit = {},
    showControls: Boolean = true,
    modifier: Modifier = Modifier
) {
    var zoom by remember { mutableIntStateOf(initialZoom.coerceIn(10, 17)) }
    var viewLat by remember { mutableDoubleStateOf(centerLat) }
    var viewLon by remember { mutableDoubleStateOf(centerLon) }

    LaunchedEffect(centerLat, centerLon) {
        viewLat = centerLat
        viewLon = centerLon
    }

    val density = LocalDensity.current
    val glass = LocalGlassTokens.current
    val routeColor = MaterialTheme.colorScheme.primary
    val centerPinColor = MaterialTheme.colorScheme.primary

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(if (glass.isDark) Color(0xFF0E232E) else Color(0xFFD7E6ED))
            .pointerInput(zoom) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val (wx, wy) = latLonToWorldPx(viewLat, viewLon, zoom)
                    val (newLat, newLon) = worldPxToLatLon(wx - dragAmount.x, wy - dragAmount.y, zoom)
                    viewLat = newLat
                    viewLon = newLon
                }
            }
    ) {
        val widthPx = with(density) { maxWidth.toPx() }.toDouble()
        val heightPx = with(density) { maxHeight.toPx() }.toDouble()
        val tileDp = with(density) { TILE_SIZE_PX.toFloat().toDp() }
        val (centerWx, centerWy) = latLonToWorldPx(viewLat, viewLon, zoom)
        val topLeftWx = centerWx - widthPx / 2.0
        val topLeftWy = centerWy - heightPx / 2.0

        val maxTileIndex = (1 shl zoom) - 1
        val minTx = floor(topLeftWx / TILE_SIZE_PX).toInt()
        val maxTx = ceil((topLeftWx + widthPx) / TILE_SIZE_PX).toInt()
        val minTy = floor(topLeftWy / TILE_SIZE_PX).toInt().coerceAtLeast(0)
        val maxTy = ceil((topLeftWy + heightPx) / TILE_SIZE_PX).toInt().coerceAtMost(maxTileIndex)

        // Real OpenStreetMap tiles
        for (tx in minTx..maxTx) {
            val wrappedTx = ((tx % (maxTileIndex + 1)) + (maxTileIndex + 1)) % (maxTileIndex + 1)
            for (ty in minTy..maxTy) {
                val offsetX = (tx * TILE_SIZE_PX - topLeftWx).roundToInt()
                val offsetY = (ty * TILE_SIZE_PX - topLeftWy).roundToInt()
                AsyncImage(
                    model = "https://tile.openstreetmap.org/$zoom/$wrappedTx/$ty.png",
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .size(tileDp)
                        .offset { IntOffset(offsetX, offsetY) }
                )
            }
        }

        // Subtle atmospheric tint in dark mode so neon markers pop smoothly
        if (glass.isDark) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x38071620))
            )
        }

        // Route polyline for Smart Trip Planner
        if (routeStops.size >= 2) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val path = Path()
                routeStops.forEachIndexed { index, stop ->
                    val (sx, sy) = latLonToWorldPx(stop.latitude, stop.longitude, zoom)
                    val px = (sx - topLeftWx).toFloat()
                    val py = (sy - topLeftWy).toFloat()
                    if (index == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                drawPath(
                    path = path,
                    color = Color.Black.copy(alpha = 0.35f),
                    style = Stroke(width = 10f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = path,
                    color = routeColor,
                    style = Stroke(
                        width = 6f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                    )
                )
            }
        }

        // Center destination dot
        run {
            val (dx, dy) = latLonToWorldPx(centerLat, centerLon, zoom)
            val px = (dx - topLeftWx).roundToInt()
            val py = (dy - topLeftWy).roundToInt()
            val halfDot = with(density) { 18.dp.roundToPx() }
            Box(
                modifier = Modifier
                    .offset { IntOffset(px - halfDot, py - halfDot) }
                    .size(36.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(centerPinColor.copy(alpha = 0.25f))
                )
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(centerPinColor)
                        .border(2.5.dp, Color.White, CircleShape)
                )
            }
        }

        // Route numbered pins
        if (routeStops.isNotEmpty()) {
            val halfRoutePin = with(density) { 14.dp.roundToPx() }
            routeStops.forEach { stop ->
                val (sx, sy) = latLonToWorldPx(stop.latitude, stop.longitude, zoom)
                val px = (sx - topLeftWx).roundToInt()
                val py = (sy - topLeftWy).roundToInt()
                if (px in -48..(widthPx.toInt() + 48) && py in -48..(heightPx.toInt() + 48)) {
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(px - halfRoutePin, py - halfRoutePin) }
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(stop.category.accent)
                            .border(2.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${stop.order}",
                            color = Color(0xFF07131A),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else {
            // Place category markers (48dp touch area via IconButton)
            places.take(30).forEach { place ->
                val (pxW, pyW) = latLonToWorldPx(place.latitude, place.longitude, zoom)
                val px = (pxW - topLeftWx).roundToInt()
                val py = (pyW - topLeftWy).roundToInt()
                val isSelected = place.id == selectedPlaceId
                if (px in -48..(widthPx.toInt() + 48) && py in -48..(heightPx.toInt() + 48)) {
                    val halfTouch = with(density) { 24.dp.roundToPx() }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(px - halfTouch, py - halfTouch) }
                            .size(48.dp)
                            .clickable { onPlaceClick(place) },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isSelected) 34.dp else 26.dp)
                                .clip(CircleShape)
                                .background(place.category.accent)
                                .border(if (isSelected) 3.dp else 2.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = place.category.icon,
                                contentDescription = place.name,
                                tint = Color(0xFF07131A),
                                modifier = Modifier.size(if (isSelected) 18.dp else 14.dp)
                            )
                        }
                    }
                }
            }
        }

        // OpenStreetMap attribution pill
        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f)
        ) {
            Text(
                text = "© OpenStreetMap",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }

        // Zoom & recenter glass controls
        if (showControls) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    shadowElevation = 4.dp
                ) {
                    Column {
                        IconButton(
                            onClick = { zoom = (zoom + 1).coerceAtMost(17) },
                            modifier = Modifier.testTag("map_zoom_in")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.cd_zoom_in),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = { zoom = (zoom - 1).coerceAtLeast(10) },
                            modifier = Modifier.testTag("map_zoom_out")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = stringResource(R.string.cd_zoom_out),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    shadowElevation = 4.dp
                ) {
                    IconButton(
                        onClick = {
                            viewLat = centerLat
                            viewLon = centerLon
                            zoom = initialZoom.coerceIn(10, 17)
                        },
                        modifier = Modifier.testTag("map_recenter")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = stringResource(R.string.cd_recenter),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
