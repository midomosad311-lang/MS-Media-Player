package com.msmedia.player.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Hand drawn 24dp icons for the actions that are not part of the small
 * material-icons-core set.  Keeping them here avoids pulling in the very large
 * extended icon dependency.
 */
object AppIcons {

    private fun vector(name: String, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.NonZero,
                pathBuilder = block
            )
        }.build()

    private fun stroke(name: String, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = block
            )
        }.build()

    val Pause = vector("Pause") {
        moveTo(6f, 5f); lineTo(10f, 5f); lineTo(10f, 19f); lineTo(6f, 19f); close()
        moveTo(14f, 5f); lineTo(18f, 5f); lineTo(18f, 19f); lineTo(14f, 19f); close()
    }

    val PlayArrow = vector("PlayArrow") {
        moveTo(7f, 4f); lineTo(20f, 12f); lineTo(7f, 20f); close()
    }

    val Trash = stroke("Trash") {
        moveTo(4f, 6f); lineTo(20f, 6f)
        moveTo(9f, 6f); lineTo(9f, 3.5f); lineTo(15f, 3.5f); lineTo(15f, 6f)
        moveTo(6f, 6f); lineTo(7f, 21f); lineTo(17f, 21f); lineTo(18f, 6f)
        moveTo(10f, 10f); lineTo(10f, 17f)
        moveTo(14f, 10f); lineTo(14f, 17f)
    }

    val Stop = vector("Stop") {
        moveTo(6f, 6f); lineTo(18f, 6f); lineTo(18f, 18f); lineTo(6f, 18f); close()
    }

    val Next = vector("Next") {
        moveTo(5f, 5f); lineTo(15f, 12f); lineTo(5f, 19f); close()
        moveTo(16f, 5f); lineTo(19f, 5f); lineTo(19f, 19f); lineTo(16f, 19f); close()
    }

    val Previous = vector("Previous") {
        moveTo(19f, 5f); lineTo(9f, 12f); lineTo(19f, 19f); close()
        moveTo(8f, 5f); lineTo(5f, 5f); lineTo(5f, 19f); lineTo(8f, 19f); close()
    }

    val Rewind = vector("Rewind") {
        moveTo(11f, 6f); lineTo(4f, 12f); lineTo(11f, 18f); close()
        moveTo(20f, 6f); lineTo(13f, 12f); lineTo(20f, 18f); close()
    }

    val Forward = vector("Forward") {
        moveTo(13f, 6f); lineTo(20f, 12f); lineTo(13f, 18f); close()
        moveTo(4f, 6f); lineTo(11f, 12f); lineTo(4f, 18f); close()
    }

    val Volume = stroke("Volume") {
        moveTo(4f, 9f); lineTo(7f, 9f); lineTo(11f, 5.5f)
        lineTo(11f, 18.5f); lineTo(7f, 15f); lineTo(4f, 15f); close()
        moveTo(14.5f, 9f)
        curveTo(15.6f, 9.8f, 16.2f, 10.9f, 16.2f, 12f)
        curveTo(16.2f, 13.1f, 15.6f, 14.2f, 14.5f, 15f)
        moveTo(17f, 6.5f)
        curveTo(18.9f, 8f, 20f, 9.9f, 20f, 12f)
        curveTo(20f, 14.1f, 18.9f, 16f, 17f, 17.5f)
    }

    val VolumeOff = stroke("VolumeOff") {
        moveTo(4f, 9f); lineTo(7f, 9f); lineTo(11f, 5.5f)
        lineTo(11f, 18.5f); lineTo(7f, 15f); lineTo(4f, 15f); close()
        moveTo(15f, 9.5f); lineTo(20f, 14.5f)
        moveTo(20f, 9.5f); lineTo(15f, 14.5f)
    }

    val Subtitles = stroke("Subtitles") {
        moveTo(3f, 5f); lineTo(21f, 5f); lineTo(21f, 19f); lineTo(3f, 19f); close()
        moveTo(6f, 11f); lineTo(12f, 11f)
        moveTo(14f, 11f); lineTo(18f, 11f)
        moveTo(6f, 15f); lineTo(16f, 15f)
    }

    val Equalizer = stroke("Equalizer") {
        moveTo(6f, 4f); lineTo(6f, 20f)
        moveTo(12f, 4f); lineTo(12f, 20f)
        moveTo(18f, 4f); lineTo(18f, 20f)
    }

    val Timer = stroke("Timer") {
        moveTo(12f, 3f); lineTo(12f, 5f)
        moveTo(9f, 3f); lineTo(15f, 3f)
        moveTo(12f, 21f)
        curveTo(7.6f, 21f, 4f, 17.4f, 4f, 13f)
        curveTo(4f, 8.6f, 7.6f, 5f, 12f, 5f)
        curveTo(16.4f, 5f, 20f, 8.6f, 20f, 13f)
        curveTo(20f, 17.4f, 16.4f, 21f, 12f, 21f)
        close()
        moveTo(12f, 9f); lineTo(12f, 13.5f); lineTo(15f, 15.5f)
    }

    val Bookmark = vector("Bookmark") {
        moveTo(6f, 3f); lineTo(18f, 3f); lineTo(18f, 21f); lineTo(12f, 16.5f); lineTo(6f, 21f); close()
    }

    private fun evenOddVector(name: String, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.EvenOdd,
                pathBuilder = block
            )
        }.build()

    val PictureInPicture = evenOddVector("PictureInPicture") {
        moveTo(3f, 5f); lineTo(21f, 5f); lineTo(21f, 19f); lineTo(3f, 19f); close()
        moveTo(12f, 11f); lineTo(19f, 11f); lineTo(19f, 17f); lineTo(12f, 17f); close()
    }

    val Fullscreen = stroke("Fullscreen") {
        moveTo(4f, 9f); lineTo(4f, 4f); lineTo(9f, 4f)
        moveTo(15f, 4f); lineTo(20f, 4f); lineTo(20f, 9f)
        moveTo(20f, 15f); lineTo(20f, 20f); lineTo(15f, 20f)
        moveTo(9f, 20f); lineTo(4f, 20f); lineTo(4f, 15f)
    }

    val FullscreenExit = stroke("FullscreenExit") {
        moveTo(9f, 4f); lineTo(9f, 9f); lineTo(4f, 9f)
        moveTo(15f, 4f); lineTo(15f, 9f); lineTo(20f, 9f)
        moveTo(15f, 20f); lineTo(15f, 15f); lineTo(20f, 15f)
        moveTo(9f, 20f); lineTo(9f, 15f); lineTo(4f, 15f)
    }

    val Speed = stroke("Speed") {
        moveTo(4f, 17f)
        curveTo(4f, 12.6f, 7.6f, 9f, 12f, 9f)
        curveTo(16.4f, 9f, 20f, 12.6f, 20f, 17f)
        moveTo(12f, 17f); lineTo(15.5f, 11.5f)
    }

    val Queue = vector("Queue") {
        moveTo(3f, 6f); lineTo(13f, 6f); lineTo(13f, 8f); lineTo(3f, 8f); close()
        moveTo(3f, 11f); lineTo(13f, 11f); lineTo(13f, 13f); lineTo(3f, 13f); close()
        moveTo(3f, 16f); lineTo(13f, 16f); lineTo(13f, 18f); lineTo(3f, 18f); close()
        moveTo(16f, 10f); lineTo(22f, 13.5f); lineTo(16f, 17f); close()
    }

    val Shuffle = stroke("Shuffle") {
        moveTo(3f, 7f); lineTo(8f, 7f); lineTo(16f, 17f); lineTo(21f, 17f)
        moveTo(3f, 17f); lineTo(8f, 17f); lineTo(12f, 12f)
        moveTo(15f, 8f); lineTo(21f, 7f)
    }

    val Repeat = stroke("Repeat") {
        moveTo(4f, 9f); lineTo(4f, 7f); lineTo(18f, 7f); lineTo(18f, 5f)
        moveTo(20f, 15f); lineTo(20f, 17f); lineTo(6f, 17f); lineTo(6f, 19f)
    }

    val Folder = vector("Folder") {
        moveTo(3f, 5f); lineTo(10f, 5f); lineTo(12f, 8f); lineTo(21f, 8f); lineTo(21f, 20f); lineTo(3f, 20f); close()
    }

    val File = vector("File") {
        moveTo(6f, 3f); lineTo(14f, 3f); lineTo(19f, 8f); lineTo(19f, 21f); lineTo(6f, 21f); close()
        moveTo(14f, 3f); lineTo(14f, 8f); lineTo(19f, 8f); close()
    }

    val Link = stroke("Link") {
        moveTo(12f, 3f)
        curveTo(7f, 3f, 3f, 7f, 3f, 12f)
        curveTo(3f, 17f, 7f, 21f, 12f, 21f)
        curveTo(17f, 21f, 21f, 17f, 21f, 12f)
        curveTo(21f, 7f, 17f, 3f, 12f, 3f)
        close()
        moveTo(3f, 12f); lineTo(21f, 12f)
        moveTo(12f, 3f); curveTo(15f, 6f, 15f, 18f, 12f, 21f)
        moveTo(12f, 3f); curveTo(9f, 6f, 9f, 18f, 12f, 21f)
    }

    val YouTube = evenOddVector("YouTube") {
        moveTo(3f, 6f); lineTo(21f, 6f); lineTo(21f, 18f); lineTo(3f, 18f); close()
        moveTo(10f, 9f); lineTo(16f, 12f); lineTo(10f, 15f); close()
    }

    val Language = stroke("Language") {
        moveTo(12f, 3f)
        curveTo(7f, 3f, 3f, 7f, 3f, 12f)
        curveTo(3f, 17f, 7f, 21f, 12f, 21f)
        curveTo(17f, 21f, 21f, 17f, 21f, 12f)
        curveTo(21f, 7f, 17f, 3f, 12f, 3f)
        close()
        moveTo(3f, 12f); lineTo(21f, 12f)
        moveTo(12f, 3f); curveTo(15f, 6f, 15f, 18f, 12f, 21f)
    }

    val Palette = vector("Palette") {
        moveTo(12f, 3f)
        curveTo(7f, 3f, 3f, 7f, 3f, 12f)
        curveTo(3f, 17f, 7f, 21f, 12f, 21f)
        lineTo(15f, 21f); lineTo(15f, 18f); lineTo(12f, 18f)
        lineTo(12f, 15f); lineTo(18f, 15f)
        curveTo(20f, 15f, 21f, 13f, 21f, 11f)
        curveTo(21f, 6.6f, 17f, 3f, 12f, 3f)
        close()
        moveTo(7f, 11f); lineTo(9f, 11f); lineTo(9f, 13f); lineTo(7f, 13f); close()
        moveTo(10.5f, 7f); lineTo(12.5f, 7f); lineTo(12.5f, 9f); lineTo(10.5f, 9f); close()
        moveTo(15f, 9f); lineTo(17f, 9f); lineTo(17f, 11f); lineTo(15f, 11f); close()
    }

    val Keyboard = stroke("Keyboard") {
        moveTo(2f, 6f); lineTo(22f, 6f); lineTo(22f, 18f); lineTo(2f, 18f); close()
        moveTo(6f, 10f); lineTo(7f, 10f)
        moveTo(10f, 10f); lineTo(11f, 10f)
        moveTo(14f, 10f); lineTo(15f, 10f)
        moveTo(18f, 10f); lineTo(19f, 10f)
        moveTo(7f, 14f); lineTo(17f, 14f)
    }

    val Tracks = vector("Tracks") {
        moveTo(3f, 5f); lineTo(21f, 5f); lineTo(21f, 8f); lineTo(3f, 8f); close()
        moveTo(3f, 10.5f); lineTo(21f, 10.5f); lineTo(21f, 13.5f); lineTo(3f, 13.5f); close()
        moveTo(3f, 16f); lineTo(21f, 16f); lineTo(21f, 19f); lineTo(3f, 19f); close()
    }

    val Sleep = vector("Sleep") {
        moveTo(20f, 14f)
        curveTo(18f, 20f, 9f, 21f, 5.5f, 15f)
        curveTo(2f, 9f, 7f, 2.5f, 14f, 3f)
        curveTo(10f, 5f, 9f, 10f, 11.5f, 13.5f)
        curveTo(13.5f, 16.5f, 17f, 17f, 20f, 14f)
        close()
    }

    val Headphones = vector("Headphones") {
        moveTo(4f, 14f); lineTo(4f, 12f)
        curveTo(4f, 7.6f, 7.6f, 4f, 12f, 4f)
        curveTo(16.4f, 4f, 20f, 7.6f, 20f, 12f)
        lineTo(20f, 14f)
        lineTo(17f, 14f); lineTo(17f, 12f)
        curveTo(17f, 9.2f, 14.8f, 7f, 12f, 7f)
        curveTo(9.2f, 7f, 7f, 9.2f, 7f, 12f)
        lineTo(7f, 14f); close()
        moveTo(4f, 14f); lineTo(8f, 14f); lineTo(8f, 21f); lineTo(4f, 21f); close()
        moveTo(16f, 14f); lineTo(20f, 14f); lineTo(20f, 21f); lineTo(16f, 21f); close()
    }

    val Aspect = stroke("Aspect") {
        moveTo(3f, 5f); lineTo(21f, 5f); lineTo(21f, 19f); lineTo(3f, 19f); close()
        moveTo(7f, 9f); lineTo(10f, 9f); lineTo(10f, 12f); lineTo(7f, 12f); close()
        moveTo(14f, 12f); lineTo(17f, 12f); lineTo(17f, 15f); lineTo(14f, 15f); close()
    }

    val AddPlaylist = vector("AddPlaylist") {
        moveTo(3f, 6f); lineTo(13f, 6f); lineTo(13f, 8f); lineTo(3f, 8f); close()
        moveTo(3f, 11f); lineTo(13f, 11f); lineTo(13f, 13f); lineTo(3f, 13f); close()
        moveTo(3f, 16f); lineTo(11f, 16f); lineTo(11f, 18f); lineTo(3f, 18f); close()
        moveTo(17f, 11f); lineTo(19f, 11f); lineTo(19f, 15f); lineTo(23f, 15f); lineTo(23f, 17f); lineTo(19f, 17f); lineTo(19f, 21f); lineTo(17f, 21f); lineTo(17f, 17f); lineTo(13f, 17f); lineTo(13f, 15f); lineTo(17f, 15f); close()
    }

    val Clock = stroke("Clock") {
        moveTo(12f, 21f)
        curveTo(7f, 21f, 3f, 17f, 3f, 12f)
        curveTo(3f, 7f, 7f, 3f, 12f, 3f)
        curveTo(17f, 3f, 21f, 7f, 21f, 12f)
        curveTo(21f, 17f, 17f, 21f, 12f, 21f)
        close()
        moveTo(12f, 7f); lineTo(12f, 12f); lineTo(16f, 14f)
    }

    val DragHandle = vector("DragHandle") {
        moveTo(4f, 9f); lineTo(20f, 9f); lineTo(20f, 11f); lineTo(4f, 11f); close()
        moveTo(4f, 14f); lineTo(20f, 14f); lineTo(20f, 16f); lineTo(4f, 16f); close()
    }

    val Search = stroke("Search") {
        moveTo(11f, 4f)
        curveTo(7.1f, 4f, 4f, 7.1f, 4f, 11f)
        curveTo(4f, 14.9f, 7.1f, 18f, 11f, 18f)
        curveTo(14.9f, 18f, 18f, 14.9f, 18f, 11f)
        curveTo(18f, 7.1f, 14.9f, 4f, 11f, 4f)
        close()
        moveTo(16f, 16f); lineTo(21f, 21f)
    }

    val History = stroke("History") {
        moveTo(3.5f, 12f)
        curveTo(3.5f, 7.3f, 7.3f, 3.5f, 12f, 3.5f)
        curveTo(16.7f, 3.5f, 20.5f, 7.3f, 20.5f, 12f)
        curveTo(20.5f, 16.7f, 16.7f, 20.5f, 12f, 20.5f)
        curveTo(9.3f, 20.5f, 6.9f, 19.3f, 5.3f, 17.4f)
        moveTo(3.5f, 16.5f); lineTo(3.5f, 12f); lineTo(8f, 12f)
        moveTo(12f, 7.5f); lineTo(12f, 12.2f); lineTo(15.6f, 14.3f)
    }

    val GitHub = stroke("GitHub") {
        moveTo(8.5f, 7f); lineTo(4f, 12f); lineTo(8.5f, 17f)
        moveTo(15.5f, 7f); lineTo(20f, 12f); lineTo(15.5f, 17f)
        moveTo(13.5f, 4.5f); lineTo(10.5f, 19.5f)
    }

    val Chat = stroke("Chat") {
        moveTo(4f, 5f); lineTo(20f, 5f); lineTo(20f, 17f); lineTo(12f, 17f)
        lineTo(7.5f, 21f); lineTo(7.5f, 17f); lineTo(4f, 17f); close()
        moveTo(8f, 9.5f); lineTo(16f, 9.5f)
        moveTo(8f, 13f); lineTo(13.5f, 13f)
    }

    val Send = stroke("Send") {
        moveTo(3f, 11f); lineTo(21f, 3f); lineTo(14f, 21f); lineTo(11.2f, 13.2f); close()
        moveTo(11.2f, 13.2f); lineTo(21f, 3f)
    }

    val Video = vector("Video") {
        moveTo(3f, 5f); lineTo(17f, 5f); lineTo(17f, 19f); lineTo(3f, 19f); close()
        moveTo(17f, 9f); lineTo(22f, 6f); lineTo(22f, 18f); lineTo(17f, 15f); close()
    }

    val Heart = stroke("Heart") {
        moveTo(12f, 20f)
        curveTo(4f, 14.5f, 3f, 10f, 5f, 6.5f)
        curveTo(7f, 3f, 11f, 4f, 12f, 7f)
        curveTo(13f, 4f, 17f, 3f, 19f, 6.5f)
        curveTo(21f, 10f, 20f, 14.5f, 12f, 20f)
        close()
    }

    val HeartFilled = vector("HeartFilled") {
        moveTo(12f, 20f)
        curveTo(4f, 14.5f, 3f, 10f, 5f, 6.5f)
        curveTo(7f, 3f, 11f, 4f, 12f, 7f)
        curveTo(13f, 4f, 17f, 3f, 19f, 6.5f)
        curveTo(21f, 10f, 20f, 14.5f, 12f, 20f)
        close()
    }

    val Share = stroke("Share") {
        moveTo(12f, 16f); lineTo(12f, 4f)
        moveTo(8f, 8f); lineTo(12f, 4f); lineTo(16f, 8f)
        moveTo(5f, 13f); lineTo(5f, 20f); lineTo(19f, 20f); lineTo(19f, 13f)
    }

    val Backup = stroke("Backup") {
        moveTo(7f, 18f)
        curveTo(3.5f, 18f, 3f, 13f, 6.5f, 12f)
        curveTo(6f, 8f, 11f, 6f, 13.5f, 9f)
        curveTo(18f, 8f, 21f, 11f, 20f, 14.5f)
        curveTo(21f, 17f, 19f, 18f, 17f, 18f)
        lineTo(7f, 18f); close()
        moveTo(12f, 21f); lineTo(12f, 12f)
        moveTo(9f, 15f); lineTo(12f, 12f); lineTo(15f, 15f)
    }

    val Restore = stroke("Restore") {
        moveTo(7f, 18f)
        curveTo(3.5f, 18f, 3f, 13f, 6.5f, 12f)
        curveTo(6f, 8f, 11f, 6f, 13.5f, 9f)
        curveTo(18f, 8f, 21f, 11f, 20f, 14.5f)
        curveTo(21f, 17f, 19f, 18f, 17f, 18f)
        lineTo(7f, 18f); close()
        moveTo(12f, 12f); lineTo(12f, 21f)
        moveTo(9f, 18f); lineTo(12f, 21f); lineTo(15f, 18f)
    }

    val Download = stroke("Download") {
        moveTo(12f, 4f); lineTo(12f, 16f)
        moveTo(8f, 12f); lineTo(12f, 16f); lineTo(16f, 12f)
        moveTo(5f, 15f); lineTo(5f, 20f); lineTo(19f, 20f); lineTo(19f, 15f)
    }

    val Smart = vector("Smart") {
        moveTo(12f, 3f); lineTo(14f, 9.5f); lineTo(21f, 12f); lineTo(14f, 14.5f)
        lineTo(12f, 21f); lineTo(10f, 14.5f); lineTo(3f, 12f); lineTo(10f, 9.5f); close()
    }

    val MoreVert = vector("MoreVert") {
        // Three stacked vertical dots
        moveTo(10.2f, 5f); lineTo(13.8f, 5f); lineTo(13.8f, 8.6f); lineTo(10.2f, 8.6f); close()
        moveTo(10.2f, 10.2f); lineTo(13.8f, 10.2f); lineTo(13.8f, 13.8f); lineTo(10.2f, 13.8f); close()
        moveTo(10.2f, 15.4f); lineTo(13.8f, 15.4f); lineTo(13.8f, 19f); lineTo(10.2f, 19f); close()
    }

    val Close = stroke("Close") {
        moveTo(6f, 6f); lineTo(18f, 18f)
        moveTo(18f, 6f); lineTo(6f, 18f)
    }

    /** Cohesive MS Media Player emblem: sleek rounded-cinema frame + play triangle. */
    val BrandMark = evenOddVector("BrandMark") {
        moveTo(5f, 3f); lineTo(19f, 3f)
        curveTo(20.66f, 3f, 22f, 4.34f, 22f, 6f)
        lineTo(22f, 18f)
        curveTo(22f, 19.66f, 20.66f, 21f, 19f, 21f)
        lineTo(5f, 21f)
        curveTo(3.34f, 21f, 2f, 19.66f, 2f, 18f)
        lineTo(2f, 6f)
        curveTo(2f, 4.34f, 3.34f, 3f, 5f, 3f)
        close()
        moveTo(9.5f, 7.8f); lineTo(16.8f, 12f); lineTo(9.5f, 16.2f); close()
    }

    /** Crisp stacked media-library silhouette with cutout play emblem. */
    val Library = evenOddVector("Library") {
        // Top stacked shelf bar
        moveTo(6f, 3f); lineTo(18f, 3f)
        curveTo(18.8f, 3f, 19.5f, 3.7f, 19.5f, 4.5f)
        curveTo(19.5f, 5.3f, 18.8f, 6f, 18f, 6f)
        lineTo(6f, 6f)
        curveTo(5.2f, 6f, 4.5f, 5.3f, 4.5f, 4.5f)
        curveTo(4.5f, 3.7f, 5.2f, 3f, 6f, 3f); close()
        // Main rounded library card
        moveTo(5f, 7.5f); lineTo(19f, 7.5f)
        curveTo(20.66f, 7.5f, 22f, 8.84f, 22f, 10.5f)
        lineTo(22f, 18f)
        curveTo(22f, 19.66f, 20.66f, 21f, 19f, 21f)
        lineTo(5f, 21f)
        curveTo(3.34f, 21f, 2f, 19.66f, 2f, 18f)
        lineTo(2f, 10.5f)
        curveTo(2f, 8.84f, 3.34f, 7.5f, 5f, 7.5f); close()
        // Cutout play triangle centered inside the library card
        moveTo(10f, 11.2f); lineTo(16f, 14.25f); lineTo(10f, 17.3f); close()
    }

    /** Organized media-sources explorer icon for "Browse Media". */
    val BrowseMedia = evenOddVector("BrowseMedia") {
        // Folder base silhouette with cutout play badge
        moveTo(3f, 6f); lineTo(9.5f, 6f); lineTo(11.5f, 8.5f); lineTo(20f, 8.5f)
        curveTo(21.1f, 8.5f, 22f, 9.4f, 22f, 10.5f)
        lineTo(22f, 18.5f)
        curveTo(22f, 19.6f, 21.1f, 20.5f, 20f, 20.5f)
        lineTo(4f, 20.5f)
        curveTo(2.9f, 20.5f, 2f, 19.6f, 2f, 18.5f)
        lineTo(2f, 7f)
        curveTo(2f, 6.45f, 2.45f, 6f, 3f, 6f); close()
        // Cutout play triangle
        moveTo(10f, 11.5f); lineTo(15.6f, 14.5f); lineTo(10f, 17.5f); close()
    }

    /** Resume-progress icon for "Incomplete Content". */
    val Incomplete = stroke("Incomplete") {
        moveTo(12f, 3.5f)
        curveTo(16.7f, 3.5f, 20.5f, 7.3f, 20.5f, 12f)
        curveTo(20.5f, 16.7f, 16.7f, 20.5f, 12f, 20.5f)
        curveTo(8.1f, 20.5f, 4.8f, 17.8f, 3.8f, 14.2f)
        moveTo(3.5f, 9.8f)
        curveTo(4.2f, 6.9f, 6.5f, 4.6f, 9.4f, 3.8f)
        moveTo(10f, 8.8f); lineTo(15.6f, 12f); lineTo(10f, 15.2f); close()
    }

    val MusicNote = stroke("MusicNote") {
        moveTo(10f, 18f)
        curveTo(10f, 19.66f, 8.66f, 21f, 7f, 21f)
        curveTo(5.34f, 21f, 4f, 19.66f, 4f, 18f)
        curveTo(4f, 16.34f, 5.34f, 15f, 7f, 15f)
        curveTo(8.66f, 15f, 10f, 16.34f, 10f, 18f)
        close()
        moveTo(10f, 18f); lineTo(10f, 6f); lineTo(19f, 4f); lineTo(19f, 16f)
        moveTo(19f, 16f)
        curveTo(19f, 17.66f, 17.66f, 19f, 16f, 19f)
        curveTo(14.34f, 19f, 13f, 17.66f, 13f, 16f)
        curveTo(13f, 14.34f, 14.34f, 13f, 16f, 13f)
        curveTo(17.66f, 13f, 19f, 14.34f, 19f, 16f)
        close()
    }

    val Sort = stroke("Sort") {
        moveTo(4f, 7f); lineTo(20f, 7f)
        moveTo(4f, 12f); lineTo(15f, 12f)
        moveTo(4f, 17f); lineTo(10f, 17f)
    }

    val Refresh = stroke("Refresh") {
        moveTo(20f, 12f)
        curveTo(20f, 16.42f, 16.42f, 20f, 12f, 20f)
        curveTo(7.58f, 20f, 4f, 16.42f, 4f, 12f)
        curveTo(4f, 7.58f, 7.58f, 4f, 12f, 4f)
        curveTo(15.3f, 4f, 18.14f, 6f, 19.35f, 8.85f)
        moveTo(20f, 4f); lineTo(20f, 9f); lineTo(15f, 9f)
    }

    val RotateScreen = stroke("RotateScreen") {
        moveTo(7f, 4f); lineTo(17f, 4f); lineTo(17f, 14f); lineTo(7f, 14f); close()
        moveTo(4f, 18f); lineTo(20f, 18f)
        moveTo(17f, 15.5f); lineTo(20f, 18f); lineTo(17f, 20.5f)
    }

    val ExternalLink = stroke("ExternalLink") {
        moveTo(14f, 4f); lineTo(20f, 4f); lineTo(20f, 10f)
        moveTo(11f, 13f); lineTo(20f, 4f)
        moveTo(19f, 14f); lineTo(19f, 19f); lineTo(5f, 19f); lineTo(5f, 5f); lineTo(10f, 5f)
    }

    val ThemeToggle = stroke("ThemeToggle") {
        moveTo(12f, 3f)
        curveTo(7.03f, 3f, 3f, 7.03f, 3f, 12f)
        curveTo(3f, 16.97f, 7.03f, 21f, 12f, 21f)
        curveTo(16.97f, 21f, 21f, 16.97f, 21f, 12f)
        curveTo(21f, 7.03f, 16.97f, 3f, 12f, 3f)
        close()
        moveTo(12f, 3f); lineTo(12f, 21f)
    }
}
