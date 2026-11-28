package com.example.jam

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface

/** Menggambar ring baterai: jalur penuh + busur terisi dari jam 12 searah jarum jam. */
object RingRenderer {

    /**
     * @param size sisi gambar (px)
     * @param thick ketebalan ring (px)
     * @param pct persen baterai 0..100
     * @param round true = ujung busur bulat, false = datar
     * @param number kalau tidak null, angka digambar di tengah ring
     * @param bolt kalau true (dan tanpa angka), ikon petir digambar di tengah ring
     */
    fun draw(
        size: Int, thick: Float, pct: Int, fill: Int, track: Int, round: Boolean,
        number: String?, numColor: Int, bolt: Boolean
    ): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val t = thick.coerceIn(1f, size / 2f)
        val inset = t / 2f
        val rect = RectF(inset, inset, size - inset, size - inset)

        p.style = Paint.Style.STROKE
        p.strokeWidth = t
        p.color = track
        c.drawOval(rect, p)

        val v = pct.coerceIn(0, 100)
        if (v > 0) {
            p.color = fill
            p.strokeCap = if (round) Paint.Cap.ROUND else Paint.Cap.BUTT
            c.drawArc(rect, -90f, 360f * v / 100f, false, p)
        }

        p.style = Paint.Style.FILL
        if (number != null) {
            p.color = numColor
            p.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            p.textAlign = Paint.Align.CENTER
            p.textSize = size * (if (number.length >= 3) 0.34f else 0.42f)
            c.drawText(number, size / 2f, size / 2f - (p.ascent() + p.descent()) / 2f, p)
        } else if (bolt) {
            val s = size.toFloat()
            val path = Path()
            path.moveTo(s * 0.56f, s * 0.20f)
            path.lineTo(s * 0.32f, s * 0.54f)
            path.lineTo(s * 0.48f, s * 0.54f)
            path.lineTo(s * 0.42f, s * 0.82f)
            path.lineTo(s * 0.68f, s * 0.44f)
            path.lineTo(s * 0.52f, s * 0.44f)
            path.close()
            p.color = fill
            c.drawPath(path, p)
        }
        return bmp
    }
}
