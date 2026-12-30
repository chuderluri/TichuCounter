package ch.tichu.counter.feature.rules.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private const val CARD_ASPECT_RATIO = 106f / 159f

@Composable
fun TichuCardRow(
    @DrawableRes groups: List<List<Int>>,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 50.dp,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        groups.forEach { group ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                group.forEach { card ->
                    TichuCardTopHalfImage(card, cardWidth = cardWidth)
                }
            }
        }
    }
}

@Composable
fun TichuCardTopHalfImage(
    @DrawableRes card: Int,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 50.dp,
) {
    val image = ImageBitmap.imageResource(card)
    val topHalfHeight = image.height / 2
    Canvas(
        modifier = modifier
            .width(cardWidth)
            .aspectRatio(image.width.toFloat() / topHalfHeight),
    ) {
        drawImage(
            image = image,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(image.width, topHalfHeight),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
            filterQuality = FilterQuality.High,
        )
    }
}

@Composable
fun TichuCardImage(
    @DrawableRes card: Int,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 38.dp,
) {
    Image(
        painter = painterResource(card),
        contentDescription = null,
        modifier = modifier
            .width(cardWidth)
            .aspectRatio(CARD_ASPECT_RATIO),
        contentScale = ContentScale.Fit,
    )
}
