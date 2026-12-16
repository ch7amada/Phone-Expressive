package org.fossify.phone.helpers

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.provider.MediaStore
import android.util.Size
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.createBitmap
import org.fossify.commons.extensions.isCredentialStorageAvailable
import org.fossify.commons.helpers.isQPlus
import org.fossify.phone.R
import org.fossify.phone.compose.components.extractContactInitials
import org.fossify.phone.compose.theme.phoneColorScheme
import org.fossify.phone.extensions.config
import org.fossify.phone.models.CallContact

class CallContactAvatarHelper(private val context: Context) {
    companion object {
        private const val MIN_AVATAR_PX = 128
        private const val INITIALS_TEXT_SCALE = 0.40f
        private const val HEAD_CENTER_Y_RATIO = 0.37f
        private const val HEAD_RADIUS_RATIO = 0.16f
        private const val SHOULDERS_LEFT_RATIO = 0.23f
        private const val SHOULDERS_TOP_RATIO = 0.59f
        private const val SHOULDERS_RIGHT_RATIO = 0.77f
        private const val SHOULDERS_BOTTOM_RATIO = 0.96f
        private const val SHOULDERS_START_ANGLE = 180f
        private const val SHOULDERS_SWEEP_ANGLE = 180f
    }

    @SuppressLint("NewApi")
    fun getCallContactAvatar(callContact: CallContact?): Bitmap? {
        var bitmap: Bitmap? = null
        if (callContact?.photoUri?.isNotEmpty() == true) {
            val photoUri = Uri.parse(callContact.photoUri)
            try {
                val contentResolver = context.contentResolver
                bitmap = if (isQPlus()) {
                    val tmbSize = context.resources.getDimension(R.dimen.list_avatar_size).toInt()
                    contentResolver.loadThumbnail(photoUri, Size(tmbSize, tmbSize), null)
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(contentResolver, photoUri)
                }
                bitmap = getCircularBitmap(bitmap!!)
            } catch (_: Exception) {
                return null
            }
        }
        return bitmap
    }

    fun getCallNotificationAvatar(callContact: CallContact?, displayName: String): Bitmap {
        return getCallContactAvatar(callContact) ?: createExpressiveAvatarBitmap(displayName)
    }

    fun getCircularBitmap(bitmap: Bitmap): Bitmap {
        val size = minOf(bitmap.width, bitmap.height)
        val output = createBitmap(size, size)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val left = (bitmap.width - size) / 2
        val top = (bitmap.height - size) / 2
        val srcRect = Rect(left, top, left + size, top + size)
        val dstRect = Rect(0, 0, size, size)
        val radius = size / 2f

        canvas.drawARGB(0, 0, 0, 0)
        canvas.drawCircle(radius, radius, radius, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(bitmap, srcRect, dstRect, paint)
        return output
    }

    private fun createExpressiveAvatarBitmap(displayName: String): Bitmap {
        val size = maxOf(context.resources.getDimensionPixelSize(R.dimen.list_avatar_size), MIN_AVATAR_PX)
        val systemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val appearance = if (context.isCredentialStorageAvailable) {
            context.config.appearance
        } else {
            PhoneAppearance()
        }
        val scheme = context.phoneColorScheme(appearance.palette, appearance.mode.isDark(systemDark))
        val buckets = listOf(
            scheme.primaryContainer to scheme.onPrimaryContainer,
            scheme.secondaryContainer to scheme.onSecondaryContainer,
            scheme.tertiaryContainer to scheme.onTertiaryContainer,
        )
        val (containerColor, contentColor) = buckets[Math.floorMod(displayName.hashCode(), buckets.size)]

        val output = createBitmap(size, size)
        val canvas = Canvas(output)
        val radius = size / 2f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = containerColor.toArgb()
            style = Paint.Style.FILL
        }
        canvas.drawCircle(radius, radius, radius, bgPaint)

        val initials = extractContactInitials(displayName)
        if (initials.isNotEmpty()) {
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = contentColor.toArgb()
                textSize = size * INITIALS_TEXT_SCALE
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val metrics = textPaint.fontMetrics
            val baseline = radius - (metrics.ascent + metrics.descent) / 2f
            canvas.drawText(initials, radius, baseline, textPaint)
        } else {
            val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = contentColor.toArgb()
                style = Paint.Style.FILL
            }
            canvas.drawCircle(radius, size * HEAD_CENTER_Y_RATIO, size * HEAD_RADIUS_RATIO, fgPaint)
            val shoulders = RectF(
                size * SHOULDERS_LEFT_RATIO,
                size * SHOULDERS_TOP_RATIO,
                size * SHOULDERS_RIGHT_RATIO,
                size * SHOULDERS_BOTTOM_RATIO,
            )
            canvas.drawArc(shoulders, SHOULDERS_START_ANGLE, SHOULDERS_SWEEP_ANGLE, true, fgPaint)
        }
        return output
    }
}
