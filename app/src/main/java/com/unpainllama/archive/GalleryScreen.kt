package com.unpainllama.archive

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView

private val placeholders = listOf(
    R.drawable.photo_1, R.drawable.photo_2, R.drawable.photo_3,
    R.drawable.photo_4, R.drawable.photo_5, R.drawable.photo_6,
).let { it + it }

@Composable
fun GalleryScreen() {
    var gallery by remember { mutableStateOf<GalleryView?>(null) }
    var viewing by remember { mutableStateOf(false) }
    BackHandler(enabled = viewing) { gallery?.closeViewer() }
    AndroidView(
        factory = { context ->
            GalleryView(context, placeholders) { viewing = it }.also { gallery = it }
        },
        modifier = Modifier.fillMaxSize().background(Color(0xFF0E1420)).safeDrawingPadding(),
    )
}
