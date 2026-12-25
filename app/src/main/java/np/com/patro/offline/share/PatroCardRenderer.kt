package np.com.patro.offline.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import np.com.patro.offline.R
import np.com.patro.offline.data.AppThemeMode
import np.com.patro.offline.engine.NepaliNumerals
import np.com.patro.offline.model.OfficialHolidayEntry
import np.com.patro.offline.model.PanchangInfo
import np.com.patro.offline.model.RashifalItem
import java.io.File
import java.io.FileOutputStream

object PatroCardRenderer {

    fun renderAndSaveShareCard(
        context: Context,
        panchang: PanchangInfo,
        holidays: List<OfficialHolidayEntry>,
        highlightedRashi: RashifalItem?,
        isNepali: Boolean,
        themeMode: AppThemeMode
    ): Uri {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val fontRegular = ResourcesCompat.getFont(context, R.font.noto_sans_devanagari) ?: Typeface.DEFAULT
        val fontBold = Typeface.create(fontRegular, Typeface.BOLD)

        val isDark = themeMode == AppThemeMode.DARK_FLOODLIGHT
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        bgPaint.shader = if (isDark) {
            LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(0xFF0A101E.toInt(), 0xFF13223D.toInt(), 0xFF0C1526.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        } else {
            LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(0xFFFDFBF7.toInt(), 0xFFF4EFE4.toInt(), 0xFFFAF7F0.toInt()),
                floatArrayOf(0f, 0.6f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle ambient floodlight circle in dark mode
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDark) 0x26E5484D else 0x14C62828
        }
        canvas.drawCircle(width - 140f, 170f, 260f, glowPaint)

        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDark) 0xE0162135.toInt() else 0xFFFFFFFF.toInt()
        }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = if (isDark) 0xFF2B3E5E.toInt() else 0xFFE3DDD1.toInt()
        }

        val outerRect = RectF(56f, 56f, width - 56f, height - 56f)
        canvas.drawRoundRect(outerRect, 42f, 42f, cardBgPaint)
        canvas.drawRoundRect(outerRect, 42f, 42f, cardBorderPaint)

        // Top Crimson header bar
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDark) 0xFFE5484D.toInt() else 0xFFC62828.toInt()
        }
        val goldColor = if (isDark) 0xFFF5B731.toInt() else 0xFFB45309.toInt()
        val inkColor = if (isDark) 0xFFF4F7FB.toInt() else 0xFF1A2233.toInt()
        val subInkColor = if (isDark) 0xFFB0C0D8.toInt() else 0xFF566175.toInt()

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fontBold
            color = accentPaint.color
            textSize = 36f
        }
        val appTitle = if (isNpOrEn(isNepali)) "नेपाली पात्रो तथा पञ्चाङ्ग" else "NEPALI PATRO & PANCHANG"
        canvas.drawText(appTitle, 108f, 136f, textPaint)

        val cityPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fontRegular
            color = subInkColor
            textSize = 30f
            textAlign = Paint.Align.RIGHT
        }
        val cityLabel = if (isNepali) panchang.city.nameNp else panchang.city.nameEn
        canvas.drawText(cityLabel, width - 108f, 136f, cityPaint)

        // Hero Date Block
        val dayStr = if (isNepali) {
            NepaliNumerals.toNepaliDigits(panchang.bsDate.day)
        } else {
            panchang.bsDate.day.toString()
        }
        val heroNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fontBold
            color = inkColor
            textSize = 152f
        }
        canvas.drawText(dayStr, 108f, 320f, heroNumPaint)

        val monthYearStr = if (isNepali) {
            "${NepaliNumerals.BS_MONTHS_NP[panchang.bsDate.month - 1]} ${NepaliNumerals.toNepaliDigits(panchang.bsDate.year)} बि.सं."
        } else {
            "${NepaliNumerals.BS_MONTHS_EN[panchang.bsDate.month - 1]} ${panchang.bsDate.year} BS"
        }
        val heroMonthPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fontBold
            color = inkColor
            textSize = 48f
        }
        canvas.drawText(monthYearStr, 315f, 250f, heroMonthPaint)

        val weekdayStr = if (isNepali) {
            NepaliNumerals.WEEKDAYS_NP[panchang.weekdayIndex]
        } else {
            NepaliNumerals.WEEKDAYS_EN[panchang.weekdayIndex]
        }
        val adDateStr = NepaliNumerals.formatAdDate(panchang.adDate, false)
        val heroSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fontRegular
            color = goldColor
            textSize = 34f
        }
        canvas.drawText("$weekdayStr  •  $adDateStr", 315f, 305f, heroSubPaint)

        // Holiday Pill if present
        var yCursor = 390f
        if (holidays.isNotEmpty()) {
            val holTitle = if (isNepali) holidays.first().titleNp else holidays.first().titleEn
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isDark) 0x33E5484D else 0x1AC62828
            }
            val pillRect = RectF(108f, yCursor - 42f, width - 108f, yCursor + 24f)
            canvas.drawRoundRect(pillRect, 18f, 18f, pillPaint)
            val holTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fontBold
                color = accentPaint.color
                textSize = 30f
            }
            canvas.drawText("★ $holTitle", 136f, yCursor, holTextPaint)
            yCursor += 74f
        }

        // Panchang Table Card
        val sectionRect = RectF(104f, yCursor, width - 104f, yCursor + 490f)
        val innerFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDark) 0xFF1D2B44.toInt() else 0xFFF7F4EC.toInt()
        }
        canvas.drawRoundRect(sectionRect, 28f, 28f, innerFill)

        val rows = listOf(
            (if (isNepali) "तिथि / पक्ष" else "Tithi / Paksha") to
                if (isNepali) "${panchang.lunarMonthNp} ${panchang.pakshaNp} ${panchang.tithiNameNp} (${panchang.tithiEndTime})"
                else "${panchang.lunarMonthEn} ${panchang.pakshaEn} ${panchang.tithiNameEn} (${panchang.tithiEndTime})",
            (if (isNepali) "नक्षत्र" else "Nakshatra") to
                if (isNepali) "${panchang.nakshatraNameNp} (चरण ${NepaliNumerals.toNepaliDigits(panchang.nakshatraPada)}) • ${panchang.nakshatraEndTime}"
                else "${panchang.nakshatraNameEn} (Pada ${panchang.nakshatraPada}) • ${panchang.nakshatraEndTime}",
            (if (isNepali) "योग / करण" else "Yoga / Karana") to
                if (isNepali) "${panchang.yogaNameNp}  |  ${panchang.karanaNameNp}"
                else "${panchang.yogaNameEn}  |  ${panchang.karanaNameEn}",
            (if (isNepali) "चन्द्र राशि" else "Chandra Rashi") to
                if (isNepali) panchang.chandraRashiNp else panchang.chandraRashiEn,
            (if (isNepali) "सूर्योदय / सूर्यास्त" else "Sunrise / Sunset") to
                "${panchang.sunriseTime}  /  ${panchang.sunsetTime}",
            (if (isNepali) "अभिजित मुहूर्त" else "Abhijit Muhurta") to
                "${NepaliNumerals.formatTimeMinutes(panchang.abhijitMuhurta.startMinutes, isNepali)} – ${NepaliNumerals.formatTimeMinutes(panchang.abhijitMuhurta.endMinutes, isNepali)}",
            (if (isNepali) "राहु काल" else "Rahu Kaal") to
                "${NepaliNumerals.formatTimeMinutes(panchang.rahuKaal.startMinutes, isNepali)} – ${NepaliNumerals.formatTimeMinutes(panchang.rahuKaal.endMinutes, isNepali)}"
        )

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fontBold
            color = subInkColor
            textSize = 27f
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fontRegular
            color = inkColor
            textSize = 28f
        }

        var rowY = yCursor + 60f
        for ((lbl, value) in rows) {
            canvas.drawText(lbl, 138f, rowY, labelPaint)
            canvas.drawText(value.take(48), 400f, rowY, valPaint)
            rowY += 64f
        }

        yCursor += 536f

        // Rashifal or Muhurta Footer Card
        val footerRect = RectF(104f, yCursor, width - 104f, height - 140f)
        canvas.drawRoundRect(footerRect, 28f, 28f, innerFill)

        val footerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fontBold
            color = goldColor
            textSize = 31f
        }
        val footerBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fontRegular
            color = inkColor
            textSize = 28f
        }

        if (highlightedRashi != null) {
            val rTitle = if (isNepali) {
                "राशिफल (${highlightedRashi.rashiNp}) • शुभ अंक ${NepaliNumerals.toNepaliDigits(highlightedRashi.luckyNumber)}"
            } else {
                "Rashifal (${highlightedRashi.rashiEn}) • Lucky #${highlightedRashi.luckyNumber}"
            }
            canvas.drawText(rTitle, 138f, yCursor + 54f, footerTitlePaint)
            val body = if (isNepali) highlightedRashi.summaryNp else highlightedRashi.summaryEn
            drawWrappedText(canvas, body, 138f, yCursor + 105f, width - 276f, 40f, footerBodyPaint)
        } else {
            val alertTitle = if (isNepali) "विशेष योग तथा सतर्कता" else "Daily Alerts & Muhurta"
            canvas.drawText(alertTitle, 138f, yCursor + 54f, footerTitlePaint)
            val bhadraText = if (panchang.isBhadraActive) {
                if (isNepali) "भद्रा: ${panchang.bhadraWindow}" else "Bhadra: ${panchang.bhadraWindow}"
            } else {
                if (isNepali) "भद्रा: आज भद्रा छैन" else "Bhadra: Clear today"
            }
            val panchakText = if (panchang.isPanchakActive) {
                if (isNepali) "पञ्चक: ${panchang.panchakTypeNp}" else "Panchak: ${panchang.panchakTypeEn}"
            } else {
                if (isNepali) "पञ्चक: आज पञ्चक छैन" else "Panchak: Clear today"
            }
            canvas.drawText(bhadraText, 138f, yCursor + 108f, footerBodyPaint)
            canvas.drawText(panchakText, 138f, yCursor + 154f, footerBodyPaint)
        }

        // Bottom watermark
        val footNotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fontRegular
            color = subInkColor
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        val footText = if (isNepali) {
            "१००% अफलाइन नेपाली पात्रो • नेपाल मानक समय (UTC+०५:४५)"
        } else {
            "100% Offline Nepali Patro • Nepal Standard Time (UTC+05:45)"
        }
        canvas.drawText(footText, width / 2f, height - 86f, footNotePaint)

        val outDir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val outFile = File(outDir, "patro_share_${panchang.bsDate.toIsoKey()}.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
        }
        bitmap.recycle()

        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
    }

    private fun isNpOrEn(isNepali: Boolean): Boolean = isNepali

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        lineHeight: Float,
        paint: Paint
    ) {
        val words = text.split(" ")
        var line = StringBuilder()
        var y = startY
        for (word in words) {
            val test = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(test) <= maxWidth) {
                line = StringBuilder(test)
            } else {
                canvas.drawText(line.toString(), x, y, paint)
                y += lineHeight
                line = StringBuilder(word)
            }
        }
        if (line.isNotEmpty()) {
            canvas.drawText(line.toString(), x, y, paint)
        }
    }
}
