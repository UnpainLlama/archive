package com.unpainllama.archive

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Background = Color(0xFF0E1420)
private val Surface = Color(0xFF182033)
private val Blue = Color(0xFF4C9AFF)
private val Muted = Color(0xFF8E96A8)
private const val USED_FRACTION = 0.65f
private const val USED_LABEL = "24.8 GB"

private class Action(val label: String, val icon: ImageVector, val tint: Color, val card: Color)
private val FolderIcon = icon("M4,4h5l2,2.5h9a2,2 0 0 1 2,2V18a2,2 0 0 1 -2,2H4a2,2 0 0 1 -2,-2V6a2,2 0 0 1 2,-2z", filled = true)
private val UploadIcon = icon("M12,15V4M7,9l5,-5l5,5M4,15v5h16v-5")
private val PhotoIcon = icon("M5,3h14a2,2 0 0 1 2,2v14a2,2 0 0 1 -2,2H5a2,2 0 0 1 -2,-2V5a2,2 0 0 1 2,-2zM8.5,7a1.5,1.5 0 1 1 -0.01,0zM21,15l-5,-5L5,21")
private val DocumentIcon = icon("M6,2h8l6,6v12a2,2 0 0 1 -2,2H6a2,2 0 0 1 -2,-2V4a2,2 0 0 1 2,-2zM14,2v6h6M8,13h8M8,17h8")
private val CloudIcon = icon("M17.5,19H9a7,7 0 1 1 6.71,-9h1.79a4.5,4.5 0 1 1 0,9z")
private val actions = listOf(
    Action("Browse Files", FolderIcon, Blue, Color(0xFF192846)),
    Action("Upload", UploadIcon, Color(0xFFA78BFA), Color(0xFF282245)),
    Action("Photos", PhotoIcon, Color(0xFF3DD598), Color(0xFF132E2B)),
    Action("Documents", DocumentIcon, Color(0xFFFF9F55), Color(0xFF35241D)),
)
private val folders = listOf("Photos" to 12, "Documents" to 8, "Work" to 6, "Personal" to 10)

@Composable
fun FileManagerScreen(onOpenPhotos: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Background).safeDrawingPadding()
            .verticalScroll(rememberScrollState()).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StorageRing(Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(4.dp))
        actions.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { action ->
                    ActionCard(action, Modifier.weight(1f), onOpenPhotos.takeIf { action.label == "Photos" })
                }
            }
        }
        Text("Folders", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
        folders.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { (name, count) ->
                    FolderCard(name, count, Modifier.weight(1f), onOpenPhotos.takeIf { name == "Photos" })
                }
            }
        }
        CloudFooter()
    }
}

@Composable
private fun StorageRing(modifier: Modifier = Modifier) {
    Box(modifier.size(140.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val width = 10.dp.toPx()
            val stroke = Stroke(width, cap = StrokeCap.Round)
            val topLeft = androidx.compose.ui.geometry.Offset(width / 2, width / 2)
            val arc = androidx.compose.ui.geometry.Size(size.width - width, size.height - width)
            drawArc(Surface, 0f, 360f, false, topLeft, arc, style = stroke)
            drawArc(Blue, -90f, 360f * USED_FRACTION, false, topLeft, arc, style = stroke)
        }
        Text(USED_LABEL, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ActionCard(action: Action, modifier: Modifier, onClick: (() -> Unit)?) {
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(action.card)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 122.dp).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(action.icon, contentDescription = null, tint = action.tint, modifier = Modifier.size(34.dp))
        Spacer(Modifier.height(10.dp))
        Text(action.label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun FolderCard(name: String, count: Int, modifier: Modifier, onClick: (() -> Unit)?) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(Surface)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(16.dp),
    ) {
        Icon(FolderIcon, contentDescription = null, tint = Blue, modifier = Modifier.size(34.dp))
        Spacer(Modifier.height(8.dp))
        Text(name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Text("$count items", color = Muted, fontSize = 13.sp)
    }
}

@Composable
private fun CloudFooter() {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF161D2E)).padding(vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(CloudIcon, contentDescription = null, tint = Blue, modifier = Modifier.size(34.dp))
        Spacer(Modifier.height(6.dp))
        Text("Your files, anywhere", color = Muted, fontSize = 13.sp)
    }
}

private fun icon(path: String, filled: Boolean = false): ImageVector {
    val paint = SolidColor(Color.Black)
    return ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(
            pathData = addPathNodes(path),
            fill = if (filled) paint else null,
            stroke = if (filled) null else paint,
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ).build()
}
