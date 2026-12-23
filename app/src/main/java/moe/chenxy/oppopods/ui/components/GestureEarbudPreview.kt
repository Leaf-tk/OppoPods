package moe.chenxy.oppopods.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.LottieComposition
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import moe.chenxy.oppopods.R
import moe.chenxy.oppopods.pods.OfficialArtworkStore
import moe.chenxy.oppopods.pods.PodImageSlot
import moe.chenxy.oppopods.pods.PodImageStore

@Composable
internal fun GestureEarbudPreview(
    side: Int,
    action: Int?,
    wireAction: Int?,
    playing: Boolean,
    description: String,
) {
    val context = LocalContext.current
    val left = side == 1
    val slot = if (left) PodImageSlot.ISLAND_LEFT else PodImageSlot.ISLAND_RIGHT
    val fallbackRes = if (left) R.drawable.melody_ear_left else R.drawable.melody_ear_right

    val previewFile = remember(context, side, action, wireAction) {
        OfficialArtworkStore.gesturePreviewFile(context, side, action, wireAction)
    }
    val previewPath = previewFile?.absolutePath
    val result = if (previewPath != null) {
        rememberLottieComposition(LottieCompositionSpec.File(previewPath))
    } else {
        null
    }
    val loaded = result?.value
    var previousComposition by remember(side) {
        mutableStateOf<LottieComposition?>(null)
    }
    if (loaded != null) {
        SideEffect { previousComposition = loaded }
    }
    val composition = loaded ?: previousComposition.takeIf { result?.isLoading == true }

    val staticFile = remember(context, slot) { PodImageStore.resolvedFile(context, slot) }
    val staticBitmap = remember(staticFile?.path, staticFile?.lastModified()) {
        staticFile?.takeIf { it.isFile && it.length() > 0 }?.let {
            runCatching { BitmapFactory.decodeFile(it.absolutePath)?.asImageBitmap() }.getOrNull()
        }
    }

    val height = (LocalConfiguration.current.screenHeightDp * 0.22f).coerceIn(88f, 176f).dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        val hasEarbudBitmap = composition?.images?.values?.any { it.bitmap != null } == true
        if (!hasEarbudBitmap) {
            if (staticBitmap != null) {
                Image(
                    bitmap = staticBitmap,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxHeight(0.8f)
                        .fillMaxWidth(0.55f),
                    contentScale = ContentScale.Fit,
                )
            } else {
                Image(
                    painter = painterResource(fallbackRes),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxHeight(0.8f)
                        .fillMaxWidth(0.55f),
                    contentScale = ContentScale.Fit,
                )
            }
        }
        if (composition != null) {
            LottieAnimation(
                composition = composition,
                iterations = LottieConstants.IterateForever,
                isPlaying = playing && loaded != null,
                modifier = Modifier.fillMaxSize(),
                maintainOriginalImageBounds = true,
            )
        }
    }
}
