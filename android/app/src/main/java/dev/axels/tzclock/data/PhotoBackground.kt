package dev.axels.tzclock.data

import android.content.Context
import android.graphics.*
import android.net.Uri

object PhotoBackground {
    // Decode a bounded image before crossing the RemoteViews binder boundary.

    fun bitmap(context: Context, uri: String, dim: Int, blur: Boolean): Bitmap? = runCatching {
        val source = Uri.parse(uri)
        fun open() = when {
            uri.startsWith("asset:photos/") -> context.assets.open(uri.removePrefix("asset:"))
            SharedAlbumParser.isPhotoUrl(uri) -> SharedAlbumRepository.photoFile(context,uri).takeIf { it.exists() }?.inputStream()
            else -> context.contentResolver.openInputStream(source)
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open()?.use { BitmapFactory.decodeStream(it, null, bounds) }
        require(bounds.outWidth > 0 && bounds.outHeight > 0)
        var sample = 1
        while (bounds.outWidth / sample > 1024 || bounds.outHeight / sample > 1024) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = open()?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: return null
        val output = Bitmap.createBitmap(640, 320, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.clipPath(Path().apply { addRoundRect(RectF(0f, 0f, 640f, 320f), 40f, 40f, Path.Direction.CW) })
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val image = if (blur) Bitmap.createScaledBitmap(decoded, 48, 24, true) else decoded
        val scale = maxOf(640f / image.width, 320f / image.height)
        val w = image.width * scale; val h = image.height * scale
        canvas.drawBitmap(image, null, RectF((640-w)/2, (320-h)/2, (640+w)/2, (320+h)/2), paint)
        canvas.drawColor(Color.argb(dim.coerceIn(10, 85) * 255 / 100, 0, 0, 0))
        val vignette = Paint().apply { shader = LinearGradient(0f,0f,0f,320f,
            intArrayOf(0x66000000,0x40000000,0xBF000000.toInt()),floatArrayOf(0f,0.5f,1f),Shader.TileMode.CLAMP) }
        canvas.drawRect(0f,0f,640f,320f,vignette)
        if (image !== decoded) image.recycle()
        decoded.recycle()
        output
    }.getOrNull()
}
