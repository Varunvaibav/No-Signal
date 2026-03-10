package com.example.musicapp.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

@Composable
fun PlaylistCoverImage(
    albumArtUris: List<Uri?>,
    size: Dp = 160.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var collageBitmap by remember(albumArtUris) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(albumArtUris) {
        if (albumArtUris.isNotEmpty()) {
            collageBitmap = createCollage(context, albumArtUris.take(4))
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (collageBitmap != null) {
            Image(
                bitmap = collageBitmap!!.asImageBitmap(),
                contentDescription = "Playlist Cover",
                modifier = Modifier.size(size),
                contentScale = ContentScale.Crop
            )
        } else {
            // Fallback to first album art or placeholder
            if (albumArtUris.isNotEmpty() && albumArtUris.first() != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(albumArtUris.first())
                        .crossfade(true)
                        .error(android.R.drawable.ic_menu_gallery)
                        .build(),
                    contentDescription = "Album Art",
                    modifier = Modifier.size(size),
                    contentScale = ContentScale.Crop
                )
            }
        }
    }
}

private suspend fun createCollage(context: Context, uris: List<Uri?>): Bitmap? = withContext(Dispatchers.IO) {
    try {
        val validUris = uris.filterNotNull()
        if (validUris.isEmpty()) return@withContext null

        val collageSize = 400 // pixels
        val collageBitmap = Bitmap.createBitmap(collageSize, collageSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(collageBitmap)
        
        // Fill with dark background
        canvas.drawColor(android.graphics.Color.parseColor("#1E1E1E"))

        val paint = Paint().apply {
            isAntiAlias = true
        }

        when (validUris.size) {
            1 -> {
                // Single image - full size
                loadAndDrawBitmap(context, validUris[0], canvas, paint, 
                    RectF(0f, 0f, collageSize.toFloat(), collageSize.toFloat()))
            }
            2 -> {
                // Two images - split vertically
                val halfWidth = collageSize / 2f
                loadAndDrawBitmap(context, validUris[0], canvas, paint,
                    RectF(0f, 0f, halfWidth, collageSize.toFloat()))
                loadAndDrawBitmap(context, validUris[1], canvas, paint,
                    RectF(halfWidth, 0f, collageSize.toFloat(), collageSize.toFloat()))
            }
            3 -> {
                // Three images - one on left, two stacked on right
                val halfWidth = collageSize / 2f
                val halfHeight = collageSize / 2f
                loadAndDrawBitmap(context, validUris[0], canvas, paint,
                    RectF(0f, 0f, halfWidth, collageSize.toFloat()))
                loadAndDrawBitmap(context, validUris[1], canvas, paint,
                    RectF(halfWidth, 0f, collageSize.toFloat(), halfHeight))
                loadAndDrawBitmap(context, validUris[2], canvas, paint,
                    RectF(halfWidth, halfHeight, collageSize.toFloat(), collageSize.toFloat()))
            }
            else -> {
                // Four or more images - 2x2 grid
                val halfWidth = collageSize / 2f
                val halfHeight = collageSize / 2f
                loadAndDrawBitmap(context, validUris[0], canvas, paint,
                    RectF(0f, 0f, halfWidth, halfHeight))
                loadAndDrawBitmap(context, validUris[1], canvas, paint,
                    RectF(halfWidth, 0f, collageSize.toFloat(), halfHeight))
                loadAndDrawBitmap(context, validUris[2], canvas, paint,
                    RectF(0f, halfHeight, halfWidth, collageSize.toFloat()))
                loadAndDrawBitmap(context, validUris[3], canvas, paint,
                    RectF(halfWidth, halfHeight, collageSize.toFloat(), collageSize.toFloat()))
            }
        }

        collageBitmap
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

private fun loadAndDrawBitmap(context: Context, uri: Uri, canvas: Canvas, paint: Paint, destRect: RectF) {
    try {
        context.contentResolver.openInputStream(uri)?.use { inputStream ->
            val bitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
            bitmap?.let {
                canvas.drawBitmap(it, null, destRect, paint)
                it.recycle()
            }
        }
    } catch (e: IOException) {
        e.printStackTrace()
    }
}
