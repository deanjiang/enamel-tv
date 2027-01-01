package com.github.mytv.android.ui.screensold.channel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.mytv.android.ui.neu.NeuPalette
import com.github.mytv.android.ui.neu.appleGlassHud
import com.github.mytv.android.ui.neu.smoothBackground
import com.github.mytv.android.ui.screen.channels.components.ChannelsChannelItemLogo
import com.github.mytv.android.ui.screensold.videoplayer.player.VideoPlayer
import com.github.mytv.android.ui.theme.MyTvTheme
import com.github.mytv.android.ui.tooling.PreviewWithLayoutGrids
import com.github.mytv.core.data.entities.channel.Channel
import com.github.mytv.core.data.entities.epg.EpgProgramme
import com.github.mytv.core.data.entities.epg.EpgProgramme.Companion.progress
import com.github.mytv.core.data.entities.epg.EpgProgramme.Companion.remainingMinutes
import com.github.mytv.core.data.entities.epg.EpgProgrammeRecent
import dev.chrisbanes.haze.HazeState

/**
 * Apple TV-style floating translucent glass channel OSD pill shown briefly when zapping channels.
 */
@Composable
fun ChannelTempScreen(
    modifier: Modifier = Modifier,
    hazeStateProvider: () -> HazeState = { HazeState() },
    channelProvider: () -> Channel = { Channel() },
    channelLineIdxProvider: () -> Int = { 0 },
    channelLinePositionProvider: (() -> Pair<Int, Int>)? = null,
    recentEpgProgrammeProvider: () -> EpgProgrammeRecent? = { null },
    isInTimeShiftProvider: () -> Boolean = { false },
    currentPlaybackEpgProgrammeProvider: () -> EpgProgramme? = { null },
    playerMetadataProvider: () -> VideoPlayer.Metadata = { VideoPlayer.Metadata() },
    realtimeBitrateProvider: () -> Int? = { null },
    isFavoriteProvider: () -> Boolean = { false },
    isZappingProvider: () -> Boolean = { false },
    showProgrammeImage: Boolean = false,
) {
    val channel = channelProvider()
    val lineTag = channelLinePositionProvider?.invoke()?.let { (pos, total) ->
        if (total > 0) "线路 $pos/$total" else null
    } ?: run {
        val lineCount = channel.lineList.size
        val safeLineIdx = channelLineIdxProvider().coerceIn(0, (lineCount - 1).coerceAtLeast(0))
        if (lineCount > 0) "线路 ${safeLineIdx + 1}/$lineCount" else null
    }
    val isZapping = isZappingProvider()
    val recentEpg = recentEpgProgrammeProvider()
    val nowProg = currentPlaybackEpgProgrammeProvider() ?: recentEpg?.now
    val nextProg = recentEpg?.next
    val videoMeta = if (isZapping) null else playerMetadataProvider().video
    val videoHeight = videoMeta?.height ?: 0
    val resTag = when {
        videoHeight <= 0 -> null
        videoHeight >= 2160 -> "4K"
        videoHeight >= 1080 -> "1080P"
        videoHeight >= 720 -> "720P"
        else -> "${videoHeight}P"
    }
    val fpsTag = videoMeta?.frameRate?.takeIf { it >= 24f }?.let { "${it.toInt()}fps" }

    CompositionLocalProvider(LocalContentColor provides NeuPalette.HudLabel) {
        Box(
            modifier = modifier
                .width(580.dp)
                .height(104.dp)
                .appleGlassHud(24.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            ChannelTempHudContent(
                channel = channel,
                nowProg = nowProg,
                nextProg = nextProg,
                lineTag = lineTag,
                resTag = resTag,
                fpsTag = fpsTag,
                isInTimeShift = isInTimeShiftProvider(),
                deferLogoLoad = isZapping,
                compact = false,
            )
        }
    }
}

@Composable
internal fun ChannelTempHudContent(
    channel: Channel,
    nowProg: EpgProgramme?,
    nextProg: EpgProgramme?,
    lineTag: String? = null,
    resTag: String?,
    fpsTag: String?,
    isInTimeShift: Boolean,
    modifier: Modifier = Modifier,
    deferLogoLoad: Boolean = false,
    compact: Boolean = false,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(if (compact) 54.dp else 76.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Channel logo badge on crisp translucent plate
        val fallbackLabel = channel.no.takeIf { channel.index >= 0 && it.isNotBlank() && it != "00" }
            ?: channel.name.take(2)
        Box(
            modifier = Modifier
                .size(width = 68.dp, height = 40.dp)
                .smoothBackground(Color.White.copy(alpha = 0.10f), 10.dp)
                .padding(horizontal = 7.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (deferLogoLoad) {
                Text(
                    text = fallbackLabel,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = NeuPalette.HudLabel,
                    maxLines = 1,
                )
            } else {
                ChannelsChannelItemLogo(
                    modifier = Modifier.fillMaxSize(),
                    channelProvider = { channel },
                ) {
                    Text(
                        text = fallbackLabel,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = NeuPalette.HudLabel,
                        maxLines = 1,
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp),
        ) {
            // Fixed Row 1: channel number + name + crisp quality tags + LIVE dot
            Row(
                modifier = Modifier.height(26.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (channel.index >= 0 && channel.no.isNotBlank() && channel.no != "00") {
                    Text(
                        text = channel.no,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = NeuPalette.AccentSoft,
                        maxLines = 1,
                    )
                }
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.2).sp,
                    ),
                    color = NeuPalette.HudLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (lineTag != null) {
                    HudMetaBadge(lineTag)
                }
                if (resTag != null) {
                    HudMetaBadge(resTag)
                }
                if (fpsTag != null) {
                    HudMetaBadge(fpsTag)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(NeuPalette.Accent)
                    )
                    Text(
                        text = if (isInTimeShift) "回看" else "LIVE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp,
                        ),
                        color = NeuPalette.HudSecondary,
                        maxLines = 1,
                    )
                }
            }

            // Fixed Row 2: current programme (or quiet live placeholder) + remaining minutes
            val validNow = nowProg?.takeIf { it.title.isNotBlank() }
            val remain = validNow?.remainingMinutes() ?: 0
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = validNow?.title ?: "直播节目",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = if (validNow != null) NeuPalette.HudLabel.copy(alpha = 0.92f) else NeuPalette.HudSecondary.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (remain > 0) {
                    Text(
                        text = "剩 ${remain} 分钟",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = NeuPalette.HudSecondary,
                        maxLines = 1,
                    )
                }
            }

            // Fixed Row 3: sleek 3dp Apple TV progress bar (always present so layout never jumps)
            val fraction = validNow?.progress()?.coerceIn(0f, 1f) ?: 0f
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (validNow != null) NeuPalette.HudTrack else NeuPalette.HudTrack.copy(alpha = 0.14f)),
            ) {
                if (fraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(NeuPalette.Accent),
                    )
                }
            }

            // Fixed Row 4 (full OSD only): next show preview or reserved blank line
            if (!compact) {
                val validNext = nextProg?.takeIf { it.title.isNotBlank() }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (validNext != null) {
                        Text(
                            text = "下一档  ${validNext.title}",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = NeuPalette.HudSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HudMetaBadge(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum",
            ),
            color = NeuPalette.HudLabel.copy(alpha = 0.9f),
            maxLines = 1,
        )
    }
}

@Preview(device = "id:automotive_1408p_landscape_with_play")
@Composable
private fun ChannelTempScreenPreview() {
    MyTvTheme {
        PreviewWithLayoutGrids {
            ChannelTempScreen(
                channelProvider = { Channel.EXAMPLE },
                recentEpgProgrammeProvider = { EpgProgrammeRecent.EXAMPLE },
            )
        }
    }
}
