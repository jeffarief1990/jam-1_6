package com.example.jam

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import java.util.Calendar

/**
 * Widget jam. Gambar jam diperbarui sekali per menit lewat alarm.
 * Jam digital (TextClock) dan stopwatch (Chronometer) digerakkan sistem sendiri.
 */
class JamWidget : AppWidgetProvider() {

    override fun onEnabled(context: Context) {
        scheduleNext(context)
    }

    override fun onDisabled(context: Context) {
        cancel(context)
    }

    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        renderAll(context)
        scheduleNext(context)
    }

    /** Widget di-resize: sesuaikan skala saja (ringan), wajah jam tidak digambar ulang. */
    override fun onAppWidgetOptionsChanged(
        context: Context,
        mgr: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, mgr, appWidgetId, newOptions)
        relayout(context, mgr, appWidgetId)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent) // APPWIDGET_UPDATE diteruskan ke onUpdate
        when (intent.action) {
            ACTION_TICK -> {
                // Layar mati: lewati menggambar ulang untuk hemat baterai.
                // Layar menyala lagi: tampilan bisa telat paling lama 1 menit.
                if (isInteractive(context)) renderAll(context)
                scheduleNext(context)
            }
            ACTION_SW_TOGGLE -> {
                Stopwatch.toggle(context)
                updateStopwatchOnly(context)
            }
            ACTION_SW_RESET -> {
                Stopwatch.reset(context)
                updateStopwatchOnly(context)
            }
            Intent.ACTION_BOOT_COMPLETED -> {
                Stopwatch.reset(context) // elapsedRealtime kembali ke nol setelah restart
                renderAll(context)
                scheduleNext(context)
            }
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED -> {
                renderAll(context)
                scheduleNext(context)
            }
        }
    }

    companion object {
        const val ACTION_TICK = "com.example.jam.TICK"
        const val ACTION_SW_TOGGLE = "com.example.jam.SW_TOGGLE"
        const val ACTION_SW_RESET = "com.example.jam.SW_RESET"

        // ukuran acuan (dp) dan batas faktor skala
        private const val REF_DP = 250f
        private const val SCALE_MIN = 0.05f
        private const val SCALE_MAX = 1.6f

        // Enam salinan stopwatch. Indeks = posisi * 2 + bentuk
        // (posisi: 0 bawah, 1 kiri, 2 kanan; bentuk: 0 horizontal, 1 vertikal).
        // Hanya satu yang tampil; yang tersembunyi tidak berdetak.
        private val SW_WRAPS = intArrayOf(
            R.id.sw_wrap_bh, R.id.sw_wrap_bv, R.id.sw_wrap_lh, R.id.sw_wrap_lv, R.id.sw_wrap_rh, R.id.sw_wrap_rv
        )
        private val SW_BGS = intArrayOf(
            R.id.sw_bg_bh, R.id.sw_bg_bv, R.id.sw_bg_lh, R.id.sw_bg_lv, R.id.sw_bg_rh, R.id.sw_bg_rv
        )
        private val SW_ROWS = intArrayOf(
            R.id.sw_row_bh, R.id.sw_row_bv, R.id.sw_row_lh, R.id.sw_row_lv, R.id.sw_row_rh, R.id.sw_row_rv
        )
        private val SW_TIMES = intArrayOf(
            R.id.sw_time_bh, R.id.sw_time_bv, R.id.sw_time_lh, R.id.sw_time_lv, R.id.sw_time_rh, R.id.sw_time_rv
        )
        private val SW_STARTS = intArrayOf(
            R.id.btn_start_bh, R.id.btn_start_bv, R.id.btn_start_lh, R.id.btn_start_lv, R.id.btn_start_rh, R.id.btn_start_rv
        )
        private val SW_RESETS = intArrayOf(
            R.id.btn_reset_bh, R.id.btn_reset_bv, R.id.btn_reset_lh, R.id.btn_reset_lv, R.id.btn_reset_rh, R.id.btn_reset_rv
        )
        private val SW_SP1 = intArrayOf(
            R.id.sp1_bh, R.id.sp1_bv, R.id.sp1_lh, R.id.sp1_lv, R.id.sp1_rh, R.id.sp1_rv
        )
        private val SW_SP2 = intArrayOf(
            R.id.sp2_bh, R.id.sp2_bv, R.id.sp2_lh, R.id.sp2_lv, R.id.sp2_rh, R.id.sp2_rv
        )

        // Teks: indeks 0 = di dalam jam, 1 = di baris info tetap di atas stopwatch.
        private val DIGITALS = intArrayOf(R.id.digital, R.id.digital_r)
        private val DATES = intArrayOf(R.id.date, R.id.date_r)
        private val BATT_BOX = intArrayOf(R.id.batt_box_in, R.id.batt_box_r)
        private val BATT_RING = intArrayOf(R.id.ring_in, R.id.ring_r)
        private val BATT_TXT = intArrayOf(R.id.battery, R.id.batt_r)

        private val HARI = arrayOf("Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu")
        private val BULAN = arrayOf(
            "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
            "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
        )

        private fun widgetIds(ctx: Context): IntArray =
            AppWidgetManager.getInstance(ctx).getAppWidgetIds(ComponentName(ctx, JamWidget::class.java))

        /** Dipanggil dari layar pengaturan setelah warna berubah. */
        fun updateAll(ctx: Context) {
            renderAll(ctx)
        }

        fun renderAll(ctx: Context) {
            val ids = widgetIds(ctx)
            if (ids.isEmpty()) return
            val mgr = AppWidgetManager.getInstance(ctx)
            val cal = Calendar.getInstance()
            // wajah jam digambar sekali, dipakai bersama oleh semua widget
            val face = ClockRenderer.draw(
                Prefs.color(ctx, Prefs.FACE),
                Prefs.color(ctx, Prefs.HAND),
                Prefs.color(ctx, Prefs.PIE),
                Prefs.color(ctx, Prefs.TEXT),
                cal,
                Prefs.num(ctx, Prefs.S_CLOCKNUM) / 100f
            )
            for (id in ids) {
                mgr.updateAppWidget(id, build(ctx, mgr, id, cal, face))
            }
        }

        /** Resize: hanya terapkan skala, ukuran teks, padding, dan posisi stopwatch. */
        private fun relayout(ctx: Context, mgr: AppWidgetManager, id: Int) {
            val rv = RemoteViews(ctx.packageName, R.layout.widget_jam)
            val d = dimFor(ctx, mgr, id)
            applyLayout(ctx, rv, d)
            applyBattery(ctx, rv, d) // ukuran ring ikut skala widget
            mgr.partiallyUpdateAppWidget(id, rv)
        }

        @Suppress("DEPRECATION")
        private fun sizeList(opts: Bundle): List<SizeF> {
            val raw = opts.get(AppWidgetManager.OPTION_APPWIDGET_SIZES) as? List<*> ?: return emptyList()
            return raw.filterIsInstance<SizeF>()
        }

        /** Ukuran widget dalam dp. Kalau belum diketahui, dipakai ukuran acuan. */
        private class Dim(val w: Float, val h: Float)

        private fun dimFor(ctx: Context, mgr: AppWidgetManager, id: Int): Dim {
            val opts = mgr.getAppWidgetOptions(id) ?: return Dim(REF_DP, REF_DP)
            val portrait = ctx.resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE
            // Portrait: lebar = MIN_WIDTH, tinggi = MAX_HEIGHT. Landscape: lebar = MAX_WIDTH, tinggi = MIN_HEIGHT.
            var w: Float
            var h: Float
            if (portrait) {
                w = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0).toFloat()
                h = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0).toFloat()
            } else {
                w = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0).toFloat()
                h = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0).toFloat()
            }
            // Android 12+: daftar ukuran, ambil entri yang cocok dengan orientasi saat ini
            if (Build.VERSION.SDK_INT >= 31) {
                val list = sizeList(opts)
                val pick = if (portrait) list.minByOrNull { it.width } else list.maxByOrNull { it.width }
                if (pick != null && pick.width > 0f && pick.height > 0f) {
                    w = pick.width
                    h = pick.height
                }
            }
            if (w <= 0f || h <= 0f) return Dim(REF_DP, REF_DP) // ukuran belum diketahui
            return Dim(w, h)
        }

        /**
         * Faktor skala dari sisi terkecil widget (dp) dibanding acuan 250dp.
         * Saklar skala mati: selalu 1.
         */
        private fun scaleOf(ctx: Context, d: Dim): Float {
            if (!Prefs.bool(ctx, Prefs.B_SCALE)) return 1f
            return (minOf(d.w, d.h) / REF_DP).coerceIn(SCALE_MIN, SCALE_MAX)
        }

        /** Tombol stopwatch: hanya ubah Chronometer dan label tombol, tidak menggambar ulang jam. */
        private fun updateStopwatchOnly(ctx: Context) {
            val ids = widgetIds(ctx)
            if (ids.isEmpty()) return
            val rv = RemoteViews(ctx.packageName, R.layout.widget_jam)
            applyStopwatch(ctx, rv)
            AppWidgetManager.getInstance(ctx).partiallyUpdateAppWidget(ids, rv)
        }

        private fun isInteractive(ctx: Context): Boolean {
            val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
            return pm.isInteractive
        }

        private fun flags() = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        private fun broadcastPi(ctx: Context, code: Int, action: String): PendingIntent =
            PendingIntent.getBroadcast(
                ctx, code,
                Intent(ctx, JamWidget::class.java).setAction(action),
                flags()
            )

        /**
         * Jadwalkan tick berikutnya tepat di pergantian menit.
         * - Layar menyala: alarm membangunkan (RTC_WAKEUP).
         * - Layar mati: alarm tidak membangunkan HP (RTC). Alarm baru dijalankan saat HP
         *   bangun lagi, jadi tidak ada bangun tiap menit semalaman.
         * Alarm tepat tidak butuh izin khusus di Android 11; di Android 12+ dipakai
         * jika diizinkan, kalau tidak, memakai alarm yang boleh sedikit melenceng.
         */
        fun scheduleNext(ctx: Context) {
            if (widgetIds(ctx).isEmpty()) {
                cancel(ctx)
                return
            }
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val now = System.currentTimeMillis()
            val at = (now / 60000L + 1) * 60000L + 150L
            val type = if (isInteractive(ctx)) AlarmManager.RTC_WAKEUP else AlarmManager.RTC
            val pi = broadcastPi(ctx, 0, ACTION_TICK)
            try {
                if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                    am.setAndAllowWhileIdle(type, at, pi)
                } else {
                    am.setExactAndAllowWhileIdle(type, at, pi)
                }
            } catch (e: SecurityException) {
                am.set(type, at, pi)
            }
        }

        fun cancel(ctx: Context) {
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.cancel(broadcastPi(ctx, 0, ACTION_TICK))
        }

        private fun dateText(cal: Calendar): String {
            val hari = HARI[cal.get(Calendar.DAY_OF_WEEK) - 1]
            val bulan = BULAN[cal.get(Calendar.MONTH)]
            val yy = String.format("%02d", cal.get(Calendar.YEAR) % 100)
            return "$hari, ${cal.get(Calendar.DAY_OF_MONTH)} $bulan '$yy"
        }

        private fun applyStopwatch(ctx: Context, rv: RemoteViews) {
            val running = Stopwatch.isRunning(ctx)
            val base = Stopwatch.displayBase(ctx)
            // Saat jeda, started=false menampilkan waktu terkumpul; saat jalan, bergerak sendiri.
            // Chronometer yang tersembunyi tidak berdetak, jadi enam salinan tetap ringan.
            for (id in SW_TIMES) rv.setChronometer(id, base, null, running)
            val label = when {
                running -> "Jeda"
                Stopwatch.accumulated(ctx) > 0L -> "Lanjut"
                else -> "Start"
            }
            for (id in SW_STARTS) rv.setTextViewText(id, label)
        }

        /**
         * Ukuran teks, padding, ikon gerigi, serta posisi, bentuk, ukuran, dan panjang stopwatch.
         * Semuanya dikali faktor skala widget. Ukuran isi bar dikali lagi dengan slider ukuran bar.
         */
        private fun applyLayout(ctx: Context, rv: RemoteViews, d: Dim) {
            val s = scaleOf(ctx, d)
            val b = Prefs.num(ctx, Prefs.S_BARSZ) / 100f   // slider ukuran bar
            val density = ctx.resources.displayMetrics.density
            fun px(dp: Float): Int = (dp * density * s).toInt()
            fun pxb(dp: Float): Int = (dp * density * s * b).toInt()
            fun sz(id: Int, key: String, mult: Float = 1f) {
                val v = (Prefs.num(ctx, key) * s * mult).coerceAtLeast(1f)
                rv.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, v)
            }

            // ukuran teks
            for (id in DIGITALS) sz(id, Prefs.S_DIGITAL)
            for (id in DATES) sz(id, Prefs.S_DATE)
            for (id in BATT_TXT) sz(id, Prefs.S_BATT)
            for (id in SW_TIMES) sz(id, Prefs.S_SW, b)
            for (id in SW_STARTS) sz(id, Prefs.S_BTN, b)
            for (id in SW_RESETS) sz(id, Prefs.S_BTN, b)

            // padding luar widget
            rv.setViewPadding(R.id.root, px(6f), px(6f), px(6f), px(6f))

            // posisi blok teks: padding atas/bawah menggeser pusat blok turun/naik
            val off = (Prefs.num(ctx, Prefs.POS_OFF) * density * s).toInt()
            rv.setViewPadding(R.id.overlay, 0, if (off > 0) off * 2 else 0, 0, if (off < 0) -off * 2 else 0)

            // ikon gerigi: kotak tetap 32dp, ukuran ikon (20dp x skala) diatur lewat padding
            val gear = (((32f - 20f * s) / 2f).coerceAtLeast(0f) * density).toInt()
            rv.setViewPadding(R.id.btn_settings, gear, gear, gear, gear)

            // isi bar: padding baris, tombol, dan jarak antar elemen (ikut slider ukuran bar)
            for (i in 0 until 6) {
                val horizontal = i % 2 == 0
                rv.setViewPadding(SW_ROWS[i], pxb(8f), pxb(8f), pxb(8f), pxb(8f))
                rv.setViewPadding(SW_STARTS[i], pxb(12f), pxb(8f), pxb(12f), pxb(8f))
                rv.setViewPadding(SW_RESETS[i], pxb(12f), pxb(8f), pxb(12f), pxb(8f))
                if (horizontal) {
                    rv.setViewPadding(SW_SP1[i], pxb(7f), 0, pxb(7f), 0)
                    rv.setViewPadding(SW_SP2[i], pxb(3f), 0, pxb(3f), 0)
                } else {
                    rv.setViewPadding(SW_SP1[i], 0, pxb(4f), 0, pxb(4f))
                    rv.setViewPadding(SW_SP2[i], 0, pxb(3f), 0, pxb(3f))
                }
            }

            // panjang bar: mode manual = persen dari sisi widget, sisanya diisi padding
            val manual = Prefs.num(ctx, Prefs.LEN_MODE) == 1
            val frac = Prefs.num(ctx, Prefs.S_LEN).coerceIn(20, 100) / 100f
            val rootPad = px(6f)
            val availW = d.w * density - 2 * rootPad

            // baris teks kini ada di kolom tengah (sejajar stopwatch), jadi tidak mengurangi panjang bar samping
            val availH = d.h * density - 2 * rootPad
            val gap = px(4f)
            fun margin(avail: Float): Int =
                if (manual) (avail * (1f - frac) / 2f).toInt().coerceAtLeast(0) else 0
            val mW = margin(availW)   // bar bawah: panjang = lebar widget
            val mH = margin(availH)   // bar samping: panjang = tinggi widget
            for (i in 0 until 6) {
                when (i / 2) {
                    0 -> rv.setViewPadding(SW_WRAPS[i], mW, gap, mW, 0)
                    1 -> rv.setViewPadding(SW_WRAPS[i], 0, mH, gap, mH)
                    else -> rv.setViewPadding(SW_WRAPS[i], gap, mH, 0, mH)
                }
                // Manual: latar penuh di belakang isi. Sesuai isi: latar menempel di isi.
                rv.setViewVisibility(SW_BGS[i], if (manual) View.VISIBLE else View.GONE)
                rv.setInt(SW_ROWS[i], "setBackgroundResource", if (manual) 0 else R.drawable.row_bg)
            }

            // tampil/sembunyi stopwatch menurut pilihan pengguna (bukan otomatis)
            val show = Prefs.bool(ctx, Prefs.B_SW_SHOW)
            val active = if (show) Prefs.num(ctx, Prefs.SW_POS).coerceIn(0, 2) * 2 + Prefs.shapeResolved(ctx) else -1
            for (i in 0 until 6) {
                rv.setViewVisibility(SW_WRAPS[i], if (i == active) View.VISIBLE else View.GONE)
            }

            // letak jam digital, tanggal, baterai: di dalam jam / baris bawah / sembunyi
            fun vis(on: Boolean) = if (on) View.VISIBLE else View.GONE
            rv.setViewVisibility(DIGITALS[0], vis(Prefs.placement(ctx, Prefs.ITEM_DIGITAL) == Prefs.PL_INSIDE))
            rv.setViewVisibility(DATES[0], vis(Prefs.placement(ctx, Prefs.ITEM_DATE) == Prefs.PL_INSIDE))
            rv.setViewVisibility(BATT_BOX[0], vis(Prefs.placement(ctx, Prefs.ITEM_BATT) == Prefs.PL_INSIDE))

            // Baris info tetap di atas stopwatch: jam digital di atas tanggal (kiri), baterai di kanan.
            val inDigital = Prefs.placement(ctx, Prefs.ITEM_DIGITAL) == Prefs.PL_ROW
            val inDate = Prefs.placement(ctx, Prefs.ITEM_DATE) == Prefs.PL_ROW
            val inBatt = Prefs.placement(ctx, Prefs.ITEM_BATT) == Prefs.PL_ROW
            rv.setViewVisibility(DIGITALS[1], vis(inDigital))
            rv.setViewVisibility(DATES[1], vis(inDate))
            rv.setViewVisibility(BATT_BOX[1], vis(inBatt))
            rv.setViewVisibility(R.id.info_left, vis(inDigital || inDate))
            rv.setViewVisibility(R.id.info_row, vis(inDigital || inDate || inBatt))
            // Sejajar stopwatch: tepi kiri/kanan baris sama dengan tepi bar (hanya saat stopwatch di bawah).
            val sideM = if (show && Prefs.num(ctx, Prefs.SW_POS) == Prefs.SWPOS_BOTTOM) mW else 0
            rv.setViewPadding(R.id.info_row, sideM, px(2f), sideM, px(2f))
            // jarak antara blok jam/tanggal dan baterai
            rv.setViewPadding(BATT_BOX[1], if (inDigital || inDate) px(12f) else 0, 0, 0, 0)
        }

        /** Instance baterai yang tampil: 0 = di dalam jam, 1 = baris info di atas stopwatch, -1 = disembunyikan. */
        private fun batteryInstance(ctx: Context): Int {
            return when (Prefs.placement(ctx, Prefs.ITEM_BATT)) {
                Prefs.PL_INSIDE -> 0
                Prefs.PL_ROW -> 1
                else -> -1
            }
        }

        /**
         * Teks, warna, dan ring baterai. Gambar ring hanya dikirim untuk satu instance yang tampil
         * (ukurannya ikut skala widget, jadi dipanggil juga saat widget di-resize).
         */
        private fun applyBattery(ctx: Context, rv: RemoteViews, d: Dim) {
            val s = scaleOf(ctx, d)
            val density = ctx.resources.displayMetrics.density
            val bi = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = bi?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = bi?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val status = bi?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            val pct = if (level >= 0 && scale > 0) level * 100 / scale else -1

            val style = Prefs.num(ctx, Prefs.RING_STYLE).coerceIn(0, 3)
            val low = pct in 0 until Prefs.num(ctx, Prefs.LOW_LEVEL) && !charging
            val txtColor = if (low) Prefs.color(ctx, Prefs.C_LOW) else Prefs.color(ctx, Prefs.BATT)
            val fill = when {
                charging -> Prefs.color(ctx, Prefs.C_CHARGE)
                low -> Prefs.color(ctx, Prefs.C_LOW)
                else -> Prefs.color(ctx, Prefs.C_RING_FILL)
            }
            val label = if (pct < 0) "--" else (if (charging) "\u26A1 " else "") + pct + "%"
            val gap = (4f * density * s).toInt()
            for (i in 0 until 2) {
                rv.setTextViewText(BATT_TXT[i], label)
                rv.setTextColor(BATT_TXT[i], txtColor)
                // gaya: 0 teks saja, 1 angka di dalam ring, 2 ring + teks, 3 ring saja
                rv.setViewVisibility(BATT_TXT[i], if (style == 0 || style == 2) View.VISIBLE else View.GONE)
                rv.setViewVisibility(BATT_RING[i], if (style == 0) View.GONE else View.VISIBLE)
                rv.setViewPadding(BATT_RING[i], 0, 0, if (style == 2) gap else 0, 0)
            }
            val inst = batteryInstance(ctx)
            if (style != 0 && inst >= 0) {
                val size = (Prefs.num(ctx, Prefs.S_RING) * density * s).toInt().coerceAtLeast(8)
                val thick = (Prefs.num(ctx, Prefs.S_THICK) * density * s).coerceAtLeast(1f)
                val number = if (style == 1) (if (pct < 0) "--" else pct.toString()) else null
                val bmp = RingRenderer.draw(
                    size, thick, pct.coerceAtLeast(0), fill, Prefs.color(ctx, Prefs.C_RING_TRACK),
                    Prefs.num(ctx, Prefs.RING_CAP) == 0, number, txtColor, charging && style == 3
                )
                rv.setImageViewBitmap(BATT_RING[inst], bmp)
            }
        }

        private fun build(ctx: Context, mgr: AppWidgetManager, id: Int, cal: Calendar, faceBmp: Bitmap): RemoteViews {
            val rv = RemoteViews(ctx.packageName, R.layout.widget_jam)

            val text = Prefs.color(ctx, Prefs.TEXT)

            // wajah analog
            rv.setImageViewBitmap(R.id.face, faceBmp)

            // jam digital (digerakkan sistem) dan tanggal, di dalam jam dan di slot baris bawah
            for (i in DIGITALS) rv.setTextColor(i, text)
            val dt = dateText(cal)
            for (i in DATES) {
                rv.setTextViewText(i, dt)
                rv.setTextColor(i, text)
            }

            // stopwatch: warna teks (enam salinan: 3 posisi x 2 bentuk)
            for (t in SW_TIMES) rv.setTextColor(t, text)
            for (b in SW_STARTS) rv.setTextColor(b, text)
            for (b in SW_RESETS) rv.setTextColor(b, text)
            applyStopwatch(ctx, rv)

            // ukuran, padding, dan posisi sesuai ukuran widget saat ini
            val d = dimFor(ctx, mgr, id)
            applyLayout(ctx, rv, d)
            applyBattery(ctx, rv, d)

            // sentuhan
            val toggle = broadcastPi(ctx, 1, ACTION_SW_TOGGLE)
            val reset = broadcastPi(ctx, 2, ACTION_SW_RESET)
            for (b in SW_STARTS) rv.setOnClickPendingIntent(b, toggle)
            for (b in SW_RESETS) rv.setOnClickPendingIntent(b, reset)
            rv.setOnClickPendingIntent(
                R.id.btn_settings,
                PendingIntent.getActivity(ctx, 3, Intent(ctx, ConfigActivity::class.java), flags())
            )
            return rv
        }
    }
}
