package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LimeDim
import com.example.ui.theme.LimePrimary
import com.example.util.LocalImageStorage

/**
 * Circular user avatar showing either the user's selected profile photo or
 * the refined geometric Kwanza 'K' brand emblem.
 */
@Composable
fun UserAvatarBadge(
    avatarPath: String?,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    var bitmap by remember(avatarPath) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(avatarPath) {
        bitmap = LocalImageStorage.decodeBitmap(avatarPath, maxDimensionPx = 256)
    }

    val currentBitmap = bitmap
    if (currentBitmap != null) {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(listOf(LimePrimary, LimeDim)),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = currentBitmap.asImageBitmap(),
                contentDescription = "Foto do perfil",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    } else {
        KwanzaBrandLogo(
            size = size,
            showContainer = true,
            modifier = modifier.clip(CircleShape),
        )
    }
}
