package com.example.jam

import android.content.Context
import android.os.SystemClock

/** Penyimpanan pengaturan warna dan status stopwatch. */
object Prefs {
    private const val FILE = "jam_prefs"

    const val FACE = "c_face"
    const val HAND = "c_hand"
    const val PIE = "c_pie"
    const val TEXT = "c_text"
    const val BATT = "c_batt"

    // warna ring baterai. C_RING_FILL kalau belum diatur mengikuti warna baterai.
    const val C_RING_FILL = "c_ringfill"
    const val C_RING_TRACK = "c_ringtrack"
    const val C_LOW = "c_lowcolor"          // baterai rendah (ring dan teks)
    const val C_CHARGE = "c_chargecolor"    // ring saat mengisi daya

    val KEYS = listOf(FACE, HAND, PIE, TEXT, BATT, C_RING_FILL, C_RING_TRACK, C_LOW, C_CHARGE)

    // ukuran teks (sp) dan posisi teks (dp, makin besar makin turun)
    const val S_DIGITAL = "n_digital"
    const val S_DATE = "n_date"
    const val S_BATT = "n_batt"
    const val S_SW = "n_sw"
    const val S_BTN = "n_btn"
    const val POS_OFF = "n_pos"

    // posisi stopwatch: 0 = bawah, 1 = kiri, 2 = kanan
    const val SW_POS = "n_swpos"
    const val SWPOS_BOTTOM = 0
    const val SWPOS_LEFT = 1
    const val SWPOS_RIGHT = 2

    // bentuk bar stopwatch: 0 = otomatis (bawah horizontal, samping vertikal), 1 = horizontal, 2 = vertikal
    const val SW_SHAPE = "n_swshape"
    const val SHAPE_AUTO = 0
    const val SHAPE_H = 1
    const val SHAPE_V = 2

    // ukuran isi bar stopwatch (%), mengalikan angka, tombol, dan padding
    const val S_BARSZ = "n_swsize"

    // panjang bar: 0 = sesuai isi, 1 = manual (S_LEN persen dari sisi widget)
    const val LEN_MODE = "n_swlenmode"
    const val S_LEN = "n_swlen"

    // ukuran angka 1-12 pada wajah jam analog (%)
    const val S_CLOCKNUM = "n_clocknum"

    // letak tiap item: 0 = di dalam jam, 1 = di baris dekat stopwatch, 2 = sembunyikan
    const val P_DIGITAL = "n_pl_digital"
    const val P_DATE = "n_pl_date"
    const val P_BATT = "n_pl_batt"
    const val PL_INSIDE = 0
    const val PL_ROW = 1
    const val PL_HIDE = 2

    // kode item
    const val ITEM_DIGITAL = 0
    const val ITEM_DATE = 1
    const val ITEM_BATT = 2

    // posisi baris itu terhadap stopwatch: 0 = di bawah stopwatch, 1 = di atas stopwatch
    const val ROW_POS = "n_rowpos"
    const val ROWPOS_BELOW = 0
    const val ROWPOS_ABOVE = 1

    // urutan item di baris (6 pilihan) dan perataan (0 = tersebar, 1 = rapat di tengah)
    const val ROW_ORDER = "n_roworder"
    const val ROW_ALIGN = "n_rowalign"
    val ROW_ORDERS = listOf(
        intArrayOf(ITEM_DATE, ITEM_DIGITAL, ITEM_BATT),
        intArrayOf(ITEM_DATE, ITEM_BATT, ITEM_DIGITAL),
        intArrayOf(ITEM_DIGITAL, ITEM_DATE, ITEM_BATT),
        intArrayOf(ITEM_DIGITAL, ITEM_BATT, ITEM_DATE),
        intArrayOf(ITEM_BATT, ITEM_DATE, ITEM_DIGITAL),
        intArrayOf(ITEM_BATT, ITEM_DIGITAL, ITEM_DATE)
    )

    // ring baterai: 0 = teks saja, 1 = angka di dalam ring, 2 = ring di samping teks, 3 = ring saja
    const val RING_STYLE = "n_ringstyle"
    const val S_RING = "n_ringsize"       // dp
    const val S_THICK = "n_ringthick"     // dp
    const val RING_CAP = "n_ringcap"      // 0 = bulat, 1 = datar
    const val LOW_LEVEL = "n_lowlevel"    // persen

    val NUM_KEYS = listOf(
        S_DIGITAL, S_DATE, S_BATT, S_SW, S_BTN, POS_OFF, SW_POS,
        SW_SHAPE, S_BARSZ, LEN_MODE, S_LEN, S_CLOCKNUM,
        P_DIGITAL, P_DATE, P_BATT, ROW_ORDER, ROW_ALIGN, ROW_POS,
        RING_STYLE, S_RING, S_THICK, RING_CAP, LOW_LEVEL
    )

    // saklar (bawaan: hidup)
    const val B_SCALE = "b_scale"        // skala teks ikut ukuran widget
    const val B_SW_SHOW = "b_sw_show"    // tampilkan stopwatch

    val BOOL_KEYS = listOf(B_SCALE, B_SW_SHOW)

    private val NUM_DEFAULTS = mapOf(
        S_DIGITAL to 17,
        S_DATE to 11,
        S_BATT to 11,
        S_SW to 20,
        S_BTN to 13,
        POS_OFF to 34,
        SW_POS to SWPOS_BOTTOM,
        SW_SHAPE to SHAPE_AUTO,
        S_BARSZ to 100,
        LEN_MODE to 0,
        S_LEN to 100,
        S_CLOCKNUM to 100,
        P_DIGITAL to PL_INSIDE,
        P_DATE to PL_INSIDE,
        P_BATT to PL_INSIDE,
        ROW_ORDER to 0,
        ROW_ALIGN to 0,
        ROW_POS to ROWPOS_BELOW,
        RING_STYLE to 0,
        S_RING to 18,
        S_THICK to 3,
        RING_CAP to 0,
        LOW_LEVEL to 20
    )

    fun num(ctx: Context, key: String): Int = sp(ctx).getInt(key, NUM_DEFAULTS[key] ?: 0)

    fun placement(ctx: Context, item: Int): Int =
        num(ctx, when (item) { ITEM_DIGITAL -> P_DIGITAL; ITEM_DATE -> P_DATE; else -> P_BATT })

    /**
     * Item yang berada di baris bawah beserta slotnya (0 kiri, 1 tengah, 2 kanan), urut sesuai pengaturan.
     * Tersebar: 1 item di tengah, 2 item di kiri dan kanan, 3 item di kiri, tengah, kanan.
     * Rapat di tengah: slot diisi berurutan dari kiri.
     */
    fun bottomSlots(ctx: Context): List<Pair<Int, Int>> {
        val order = ROW_ORDERS[num(ctx, ROW_ORDER).coerceIn(0, ROW_ORDERS.size - 1)]
        val items = order.filter { placement(ctx, it) == PL_ROW }
        val slots = if (num(ctx, ROW_ALIGN) == 0) {
            when (items.size) {
                0 -> emptyList()
                1 -> listOf(1)
                2 -> listOf(0, 2)
                else -> listOf(0, 1, 2)
            }
        } else {
            listOf(0, 1, 2).take(items.size)
        }
        return items.zip(slots)
    }

    /** Bentuk bar yang berlaku: 0 = horizontal, 1 = vertikal (otomatis mengikuti posisi). */
    fun shapeResolved(ctx: Context): Int = when (num(ctx, SW_SHAPE)) {
        SHAPE_H -> 0
        SHAPE_V -> 1
        else -> if (num(ctx, SW_POS) == SWPOS_BOTTOM) 0 else 1
    }

    fun setNum(ctx: Context, key: String, value: Int) {
        sp(ctx).edit().putInt(key, value).apply()
    }

    fun bool(ctx: Context, key: String): Boolean = sp(ctx).getBoolean(key, true)

    fun setBool(ctx: Context, key: String, value: Boolean) {
        sp(ctx).edit().putBoolean(key, value).apply()
    }

    private val DEFAULTS = mapOf(
        FACE to 0xFF202325L,
        HAND to 0xFFFFFFFFL,
        PIE to 0xFF3C5FAFL,
        TEXT to 0xFFFFFFFFL,
        BATT to 0xFFFFFFFFL,
        C_RING_FILL to 0xFFFFFFFFL,
        C_RING_TRACK to 0xFF555B5FL,
        C_LOW to 0xFFEF5350L,
        C_CHARGE to 0xFF66BB6AL
    )

    private fun sp(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun color(ctx: Context, key: String): Int {
        // warna ring terisi yang belum diatur mengikuti warna baterai
        if (key == C_RING_FILL && !sp(ctx).contains(key)) return color(ctx, BATT)
        return sp(ctx).getInt(key, (DEFAULTS[key] ?: 0xFFFFFFFFL).toInt())
    }

    fun setColor(ctx: Context, key: String, value: Int) {
        sp(ctx).edit().putInt(key, value).apply()
    }

    fun resetAll(ctx: Context) {
        val e = sp(ctx).edit()
        for (k in KEYS) e.remove(k)
        for (k in NUM_KEYS) e.remove(k)
        for (k in BOOL_KEYS) e.remove(k)
        e.apply()
    }

    // ---- status stopwatch ----
    private const val SW_RUNNING = "sw_running"
    private const val SW_BASE = "sw_base"     // elapsedRealtime saat dimulai (dikurangi waktu terkumpul)
    private const val SW_ACCUM = "sw_accum"   // milidetik terkumpul saat dijeda

    fun swRunning(ctx: Context) = sp(ctx).getBoolean(SW_RUNNING, false)
    fun swBase(ctx: Context) = sp(ctx).getLong(SW_BASE, SystemClock.elapsedRealtime())
    fun swAccum(ctx: Context) = sp(ctx).getLong(SW_ACCUM, 0L)

    fun swSave(ctx: Context, running: Boolean, base: Long, accum: Long) {
        sp(ctx).edit()
            .putBoolean(SW_RUNNING, running)
            .putLong(SW_BASE, base)
            .putLong(SW_ACCUM, accum)
            .apply()
    }
}
