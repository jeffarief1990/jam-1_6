package com.example.jam

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import java.util.Calendar

/** Layar pengaturan warna, ukuran teks, posisi teks, dan stopwatch. Perubahan langsung terlihat di widget dan pratinjau. */
class ConfigActivity : Activity() {

    private class Sw(val view: View, val color: Int)
    private class Sl(val key: String, val label: String, val min: Int, val max: Int, val unit: String)

    private val swatches = HashMap<String, MutableList<Sw>>()
    private val fields = HashMap<String, EditText>()
    private val seekBars = HashMap<String, SeekBar>()
    private val seekLabels = HashMap<String, TextView>()
    private var silent = false

    // pratinjau: tiruan widget mini yang dibangun ulang tiap ada perubahan
    private lateinit var mockHolder: FrameLayout

    // saklar dan pilihan (posisi, bentuk, panjang bar)
    private lateinit var swScale: Switch
    private lateinit var swShow: Switch
    private val radioGroups = HashMap<String, RadioGroup>()
    private val radioIds = HashMap<String, IntArray>()

    private val items = listOf(
        Prefs.FACE to "Warna wajah jam",
        Prefs.HAND to "Warna jarum",
        Prefs.PIE to "Warna irisan menit",
        Prefs.TEXT to "Warna angka, jam digital, dan stopwatch",
        Prefs.BATT to "Warna baterai",
        Prefs.C_RING_FILL to "Warna ring terisi (bawaan mengikuti warna baterai)",
        Prefs.C_RING_TRACK to "Warna jalur ring (bagian kosong)",
        Prefs.C_LOW to "Warna baterai rendah (ring dan teks)",
        Prefs.C_CHARGE to "Warna ring saat mengisi daya"
    )

    // pengelompokan warna di layar pengaturan (judul grup, kunci warna di dalamnya)
    private val colorGroups = listOf(
        "Warna wajah jam" to listOf(Prefs.FACE, Prefs.HAND, Prefs.PIE),
        "Warna angka, jam digital, dan stopwatch" to listOf(Prefs.TEXT),
        "Warna baterai" to listOf(Prefs.BATT),
        "Warna ring baterai" to listOf(Prefs.C_RING_FILL, Prefs.C_RING_TRACK, Prefs.C_LOW, Prefs.C_CHARGE)
    )

    private val sliders = listOf(
        Sl(Prefs.S_DIGITAL, "Ukuran jam digital", 10, 30, "sp"),
        Sl(Prefs.S_DATE, "Ukuran tanggal", 8, 18, "sp"),
        Sl(Prefs.S_BATT, "Ukuran baterai", 8, 18, "sp"),
        Sl(Prefs.S_SW, "Ukuran angka stopwatch", 12, 30, "sp"),
        Sl(Prefs.S_BTN, "Ukuran teks tombol", 10, 18, "sp"),
        Sl(Prefs.POS_OFF, "Posisi teks (makin besar makin ke bawah)", -40, 90, "dp"),
        Sl(Prefs.S_CLOCKNUM, "Ukuran angka jam analog", 50, 150, "%")
    )

    private val slBarSize = Sl(Prefs.S_BARSZ, "Ukuran bar (besar angka, tombol, dan ketebalan)", 50, 200, "%")
    private val slBarLen = Sl(Prefs.S_LEN, "Panjang bar", 20, 100, "% dari sisi widget")
    private val ringSliders = listOf(
        Sl(Prefs.S_RING, "Ukuran ring", 10, 48, "dp"),
        Sl(Prefs.S_THICK, "Ketebalan ring", 1, 10, "dp"),
        Sl(Prefs.LOW_LEVEL, "Batas baterai rendah (di bawah ini jadi merah)", 5, 50, "%")
    )
    private val allSliders = sliders + listOf(slBarSize, slBarLen) + ringSliders

    private val palette = listOf(
        0xFFFFFFFFL, 0xFFE0E0E0L, 0xFF9E9E9EL, 0xFF202325L, 0xFF000000L,
        0xFF3C5FAFL, 0xFF1E88E5L, 0xFF26A69AL, 0xFF66BB6AL, 0xFFFFCA28L,
        0xFFFB8C00L, 0xFFEF5350L, 0xFFAB47BCL
    )

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

    private companion object {
        const val MOCK_DP = 200      // sisi kotak pratinjau
        const val REF_DP = 250f      // ukuran widget acuan yang ditiru
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Supaya widget tetap terpasang walau layar ini ditutup dengan tombol kembali.
        val widgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        }

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(0xFF121212.toInt())

        // bagian atas yang tetap (tidak ikut scroll): judul dan pratinjau
        val top = LinearLayout(this)
        top.orientation = LinearLayout.VERTICAL
        top.setPadding(dp(20), dp(24), dp(20), dp(8))
        top.addView(text("Pengaturan Jam", Color.WHITE, 22f, 0, 8))
        buildPreview(top)
        root.addView(top)

        val scroll = ScrollView(this)
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(20), 0, dp(20), dp(32))
        scroll.addView(col)
        root.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        col.addView(
            text(
                "Perubahan langsung terlihat di widget. Pratinjau di atas hanya perkiraan: ukurannya mengikuti widget acuan (sekitar 250dp), bukan ukuran widget Anda yang sebenarnya.",
                0xFF9E9E9E.toInt(), 13f, 12, 4
            )
        )

        val sizeBody = section(col, "Ukuran dan posisi teks", true)
        swScale = addSwitch(sizeBody, "Skala teks ikut ukuran widget", Prefs.B_SCALE)
        for (sl in sliders) addSliderRow(sizeBody, sl)

        val placeBody = section(col, "Letak jam digital, tanggal, baterai", true)
        placeBody.addView(
            text(
                "Dalam jam = di atas wajah jam. Dekat stopwatch = baris tetap tepat di atas stopwatch: jam digital di atas tanggal (kiri), baterai di kanan. Lebarnya sejajar stopwatch. Ukuran teksnya diatur lewat slider di atas.",
                0xFF9E9E9E.toInt(), 12f, 4, 0
            )
        )
        val placeNames = listOf("Dalam jam", "Dekat stopwatch", "Sembunyi")
        placeBody.addView(text("Jam digital", Color.WHITE, 14f, 12, 2))
        addRadio(placeBody, Prefs.P_DIGITAL, placeNames)
        placeBody.addView(text("Tanggal", Color.WHITE, 14f, 12, 2))
        addRadio(placeBody, Prefs.P_DATE, placeNames)
        placeBody.addView(text("Baterai", Color.WHITE, 14f, 12, 2))
        addRadio(placeBody, Prefs.P_BATT, placeNames)

        val ringBody = section(col, "Ring baterai", false)
        ringBody.addView(text("Tampilan baterai", Color.WHITE, 14f, 8, 2))
        addRadio(
            ringBody, Prefs.RING_STYLE,
            listOf("Teks saja", "Angka di dalam ring", "Ring di samping teks", "Ring saja"),
            vertical = true
        )
        for (sl in ringSliders) addSliderRow(ringBody, sl)
        ringBody.addView(text("Ujung ring", Color.WHITE, 14f, 14, 2))
        addRadio(ringBody, Prefs.RING_CAP, listOf("Bulat", "Datar"))
        ringBody.addView(
            text(
                "Ukuran, ketebalan, dan warna ring berlaku kalau tampilan bukan \"Teks saja\". Warna saat mengisi hanya untuk ring.",
                0xFF9E9E9E.toInt(), 12f, 10, 0
            )
        )

        val swBody = section(col, "Stopwatch", true)
        swShow = addSwitch(swBody, "Tampilkan stopwatch", Prefs.B_SW_SHOW)
        swBody.addView(text("Posisi stopwatch", Color.WHITE, 14f, 14, 4))
        addRadio(swBody, Prefs.SW_POS, listOf("Bawah", "Kiri", "Kanan"))
        swBody.addView(text("Bentuk bar", Color.WHITE, 14f, 14, 4))
        addRadio(swBody, Prefs.SW_SHAPE, listOf("Otomatis", "Horizontal", "Vertikal"))
        addSliderRow(swBody, slBarSize)
        swBody.addView(text("Panjang bar", Color.WHITE, 14f, 14, 4))
        addRadio(swBody, Prefs.LEN_MODE, listOf("Sesuai isi", "Atur manual")) { updateLenVisibility() }
        addSliderRow(swBody, slBarLen)
        updateLenVisibility()

        val labels = items.toMap()
        for ((title, keys) in colorGroups) {
            val body = section(col, title, false)
            for (key in keys) addColorRow(body, key, labels[key] ?: key)
        }

        val btnRow = LinearLayout(this)
        btnRow.orientation = LinearLayout.HORIZONTAL
        btnRow.setPadding(0, dp(28), 0, 0)

        val reset = Button(this)
        reset.text = "Reset bawaan"
        reset.setOnClickListener {
            Prefs.resetAll(this)
            for ((key, _) in items) syncColorUi(key) // hanya tampilan; jangan menyimpan, supaya ring tetap mengikuti warna baterai
            for (sl in allSliders) {
                val v = Prefs.num(this, sl.key)
                seekBars[sl.key]?.progress = v - sl.min
                updateSliderLabel(sl, v)
            }
            silent = true
            swScale.isChecked = Prefs.bool(this, Prefs.B_SCALE)
            swShow.isChecked = Prefs.bool(this, Prefs.B_SW_SHOW)
            for ((key, g) in radioGroups) {
                val ids = radioIds[key] ?: continue
                g.check(ids[Prefs.num(this, key).coerceIn(0, ids.size - 1)])
            }
            silent = false
            updateLenVisibility()
            refresh()
        }
        val done = Button(this)
        done.text = "Selesai"
        done.setOnClickListener { finish() }
        btnRow.addView(reset, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        btnRow.addView(done, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        col.addView(btnRow)

        setContentView(root)
        JamWidget.scheduleNext(this) // pastikan alarm per menit jalan sejak widget pertama dipasang

        for ((key, _) in items) updateSwatches(key)
        refresh()
    }

    private fun text(t: String, color: Int, size: Float, padTop: Int, padBottom: Int): TextView {
        val tv = TextView(this)
        tv.text = t
        tv.setTextColor(color)
        tv.textSize = size
        tv.setPadding(0, dp(padTop), 0, dp(padBottom))
        return tv
    }

    /** Bagian yang bisa dibuka/ditutup. Mengembalikan wadah isi. Keadaan buka/tutup tidak disimpan. */
    private fun section(parent: LinearLayout, title: String, startOpen: Boolean): LinearLayout {
        val header = text("", 0xFF4FC3F7.toInt(), 16f, 20, 8)
        val body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        var open = startOpen
        fun render() {
            header.text = (if (open) "\u25BE " else "\u25B8 ") + title
            body.visibility = if (open) View.VISIBLE else View.GONE
        }
        header.setOnClickListener {
            open = !open
            render()
        }
        render()
        parent.addView(header)
        parent.addView(body)
        return body
    }

    private fun addSwitch(parent: LinearLayout, label: String, key: String): Switch {
        val sw = Switch(this)
        sw.text = label
        sw.setTextColor(Color.WHITE)
        sw.textSize = 14f
        sw.setPadding(0, dp(10), 0, dp(10))
        sw.isChecked = Prefs.bool(this, key)
        sw.setOnCheckedChangeListener { _, checked ->
            if (silent) return@setOnCheckedChangeListener
            Prefs.setBool(this, key, checked)
            refresh()
        }
        parent.addView(sw)
        return sw
    }

    /** Pilihan satu dari beberapa, disimpan sebagai indeks (0, 1, 2, ...) di Prefs. */
    private fun addRadio(
        parent: LinearLayout, key: String, names: List<String>,
        vertical: Boolean = false, onChange: (() -> Unit)? = null
    ) {
        val ids = IntArray(names.size) { View.generateViewId() }
        val g = RadioGroup(this)
        g.orientation = if (vertical) RadioGroup.VERTICAL else RadioGroup.HORIZONTAL
        for (i in names.indices) {
            val rb = RadioButton(this)
            rb.id = ids[i]
            rb.text = names[i]
            rb.setTextColor(Color.WHITE)
            rb.textSize = 13f
            if (vertical) {
                g.addView(rb, RadioGroup.LayoutParams(RadioGroup.LayoutParams.MATCH_PARENT, RadioGroup.LayoutParams.WRAP_CONTENT))
            } else {
                g.addView(rb, RadioGroup.LayoutParams(0, RadioGroup.LayoutParams.WRAP_CONTENT, 1f))
            }
        }
        g.check(ids[Prefs.num(this, key).coerceIn(0, names.size - 1)])
        g.setOnCheckedChangeListener { _, checkedId ->
            if (silent) return@setOnCheckedChangeListener
            val idx = ids.indexOf(checkedId)
            if (idx >= 0) {
                Prefs.setNum(this, key, idx)
                onChange?.invoke()
                refresh()
            }
        }
        radioGroups[key] = g
        radioIds[key] = ids
        parent.addView(g)
    }

    /** Slider panjang bar hanya muncul saat panjang bar diatur manual. */
    private fun updateLenVisibility() {
        val vis = if (Prefs.num(this, Prefs.LEN_MODE) == 1) View.VISIBLE else View.GONE
        seekLabels[Prefs.S_LEN]?.visibility = vis
        seekBars[Prefs.S_LEN]?.visibility = vis
    }

    /** Tempat pratinjau: tiruan widget mini pada ukuran acuan, diisi ulang oleh rebuildMock(). */
    private fun buildPreview(parent: LinearLayout) {
        mockHolder = FrameLayout(this)
        val flp = LinearLayout.LayoutParams(dp(MOCK_DP), dp(MOCK_DP))
        flp.gravity = Gravity.CENTER_HORIZONTAL
        mockHolder.layoutParams = flp
        parent.addView(mockHolder)
    }

    /**
     * Satu bar stopwatch tiruan. Aturan sama dengan widget: bentuk (0 horizontal, 1 vertikal),
     * ukuran isi dari slider ukuran bar, dan panjang (sesuai isi atau persen dari sisi widget).
     * k = faktor ukuran tiruan terhadap widget acuan; avail = sisi yang tersedia (px).
     */
    private fun mockBar(pos: Int, shape: Int, k: Float, avail: Int): FrameLayout {
        val density = resources.displayMetrics.density
        val b = Prefs.num(this, Prefs.S_BARSZ) / 100f
        fun p(v: Float): Int = (v * k * b * density + 0.5f).toInt()
        val txt = Prefs.color(this, Prefs.TEXT)
        val medium = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        val manual = Prefs.num(this, Prefs.LEN_MODE) == 1
        val frac = Prefs.num(this, Prefs.S_LEN).coerceIn(20, 100) / 100f
        val m = if (manual) (avail * (1f - frac) / 2f).toInt().coerceAtLeast(0) else 0
        val gap = (4f * k * density + 0.5f).toInt()
        val horizontal = shape == 0

        val outer = FrameLayout(this)
        when (pos) {
            Prefs.SWPOS_LEFT -> outer.setPadding(0, m, gap, m)
            Prefs.SWPOS_RIGHT -> outer.setPadding(gap, m, 0, m)
            else -> outer.setPadding(m, gap, m, 0)
        }
        if (manual) {
            val bg = FrameLayout(this)
            bg.setBackgroundResource(R.drawable.row_bg)
            outer.addView(bg, FrameLayout.LayoutParams(-1, -1))
        }

        val row = LinearLayout(this)
        row.orientation = if (horizontal) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
        row.gravity = Gravity.CENTER
        row.setPadding(p(8f), p(8f), p(8f), p(8f))
        if (!manual) row.setBackgroundResource(R.drawable.row_bg)
        val rowW = if (pos == Prefs.SWPOS_BOTTOM && horizontal) -1 else -2
        outer.addView(row, FrameLayout.LayoutParams(rowW, -2, Gravity.CENTER))

        val time = TextView(this)
        time.text = "00:12"
        time.typeface = medium
        time.gravity = Gravity.CENTER
        time.setTextColor(txt)
        time.setTextSize(TypedValue.COMPLEX_UNIT_SP, Prefs.num(this, Prefs.S_SW) * k * b)
        val tlp = LinearLayout.LayoutParams(-2, -2)
        if (!horizontal) tlp.gravity = Gravity.CENTER_HORIZONTAL
        row.addView(time, tlp)

        fun spacer(hPx: Int, vPx: Int) {
            row.addView(View(this), LinearLayout.LayoutParams(hPx, vPx))
        }
        fun button(label: String) {
            val bt = TextView(this)
            bt.text = label
            bt.typeface = medium
            bt.gravity = Gravity.CENTER
            bt.setTextColor(txt)
            bt.setTextSize(TypedValue.COMPLEX_UNIT_SP, Prefs.num(this, Prefs.S_BTN) * k * b)
            bt.setBackgroundResource(R.drawable.btn_bg)
            bt.setPadding(p(12f), p(8f), p(12f), p(8f))
            row.addView(bt, LinearLayout.LayoutParams(if (horizontal) -2 else -1, -2))
        }
        if (horizontal) spacer(p(14f), 1) else spacer(1, p(8f))
        button("Start")
        if (horizontal) spacer(p(6f), 1) else spacer(1, p(6f))
        button("Reset")
        return outer
    }

    /** Baterai tiruan sesuai gaya ring (71%, tidak mengisi). */
    private fun mockBattery(k: Float): View {
        val density = resources.displayMetrics.density
        val style = Prefs.num(this, Prefs.RING_STYLE).coerceIn(0, 3)
        val color = Prefs.color(this, Prefs.BATT)
        val medium = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        val box = LinearLayout(this)
        box.orientation = LinearLayout.HORIZONTAL
        box.gravity = Gravity.CENTER
        if (style != 0) {
            val size = (Prefs.num(this, Prefs.S_RING) * k * density).toInt().coerceAtLeast(6)
            val thick = Prefs.num(this, Prefs.S_THICK) * k * density
            val iv = ImageView(this)
            iv.setImageBitmap(
                RingRenderer.draw(
                    size, thick, 71, Prefs.color(this, Prefs.C_RING_FILL), Prefs.color(this, Prefs.C_RING_TRACK),
                    Prefs.num(this, Prefs.RING_CAP) == 0, if (style == 1) "71" else null, color, false
                )
            )
            if (style == 2) iv.setPadding(0, 0, (4f * k * density).toInt(), 0)
            box.addView(iv, LinearLayout.LayoutParams(-2, -2))
        }
        if (style == 0 || style == 2) {
            val tv = TextView(this)
            tv.text = "71%"
            tv.typeface = medium
            tv.setTextColor(color)
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, Prefs.num(this, Prefs.S_BATT) * k)
            box.addView(tv, LinearLayout.LayoutParams(-2, -2))
        }
        return box
    }

    /** Item teks tiruan: 0 jam digital, 1 tanggal, 2 baterai. */
    private fun mockItem(item: Int, k: Float): View {
        if (item == Prefs.ITEM_BATT) return mockBattery(k)
        val medium = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        val tv = TextView(this)
        tv.typeface = medium
        tv.gravity = Gravity.CENTER
        tv.setTextColor(Prefs.color(this, Prefs.TEXT))
        if (item == Prefs.ITEM_DIGITAL) {
            tv.text = "10:53:56"
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, Prefs.num(this, Prefs.S_DIGITAL) * k)
        } else {
            tv.text = "Sabtu, 28 Nov '26"
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, Prefs.num(this, Prefs.S_DATE) * k)
        }
        return tv
    }

    /** Bangun ulang pratinjau: wajah jam + teks + bar stopwatch + baris bawah sesuai pengaturan sekarang. */
    private fun rebuildMock() {
        mockHolder.removeAllViews()
        val density = resources.displayMetrics.density
        val k = MOCK_DP / REF_DP
        val box = dp(MOCK_DP)
        val pad = (6f * k * density + 0.5f).toInt()

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(pad, pad, pad, pad)
        val outline = GradientDrawable()
        outline.setColor(0x0DFFFFFF)
        outline.setStroke(dp(1), 0xFF444444.toInt())
        outline.cornerRadius = dp(6).toFloat()
        root.background = outline
        mockHolder.addView(root, FrameLayout.LayoutParams(box, box))

        val show = Prefs.bool(this, Prefs.B_SW_SHOW)
        val pos = Prefs.num(this, Prefs.SW_POS).coerceIn(0, 2)
        val shape = Prefs.shapeResolved(this)

        val availW = box - 2 * pad
        val availH = box - 2 * pad

        val main = LinearLayout(this)
        main.orientation = LinearLayout.HORIZONTAL
        root.addView(main, LinearLayout.LayoutParams(-1, 0, 1f))

        if (show && pos == Prefs.SWPOS_LEFT) {
            main.addView(mockBar(pos, shape, k, availH), LinearLayout.LayoutParams(-2, -1))
        }

        val center = LinearLayout(this)
        center.orientation = LinearLayout.VERTICAL
        main.addView(center, LinearLayout.LayoutParams(0, -1, 1f))

        val faceFrame = FrameLayout(this)
        center.addView(faceFrame, LinearLayout.LayoutParams(-1, 0, 1f))

        val face = ImageView(this)
        face.scaleType = ImageView.ScaleType.FIT_CENTER
        face.setImageBitmap(
            ClockRenderer.draw(
                Prefs.color(this, Prefs.FACE),
                Prefs.color(this, Prefs.HAND),
                Prefs.color(this, Prefs.PIE),
                Prefs.color(this, Prefs.TEXT),
                Calendar.getInstance(),
                Prefs.num(this, Prefs.S_CLOCKNUM) / 100f
            )
        )
        faceFrame.addView(face, FrameLayout.LayoutParams(-1, -1))

        // item yang berada di dalam jam, urutan tetap: jam digital, tanggal, baterai
        val overlay = LinearLayout(this)
        overlay.orientation = LinearLayout.VERTICAL
        overlay.gravity = Gravity.CENTER
        for (item in listOf(Prefs.ITEM_DIGITAL, Prefs.ITEM_DATE, Prefs.ITEM_BATT)) {
            if (Prefs.placement(this, item) == Prefs.PL_INSIDE) overlay.addView(mockItem(item, k))
        }
        val off = (Prefs.num(this, Prefs.POS_OFF) * k * density).toInt()
        overlay.setPadding(0, if (off > 0) off * 2 else 0, 0, if (off < 0) -off * 2 else 0)
        faceFrame.addView(overlay, FrameLayout.LayoutParams(-1, -1))

        // baris info tetap di atas stopwatch, sejajar lebarnya
        val rowView = mockInfoRow(k, if (show && pos == Prefs.SWPOS_BOTTOM) {
            val manual = Prefs.num(this, Prefs.LEN_MODE) == 1
            val frac = Prefs.num(this, Prefs.S_LEN).coerceIn(20, 100) / 100f
            if (manual) (availW * (1f - frac) / 2f).toInt().coerceAtLeast(0) else 0
        } else 0)
        if (rowView != null) center.addView(rowView, LinearLayout.LayoutParams(-1, -2))
        if (show && pos == Prefs.SWPOS_BOTTOM) {
            center.addView(mockBar(pos, shape, k, availW), LinearLayout.LayoutParams(-1, -2))
        }
        if (show && pos == Prefs.SWPOS_RIGHT) {
            main.addView(mockBar(pos, shape, k, availH), LinearLayout.LayoutParams(-2, -1))
        }
    }

    /** Baris info tiruan: jam digital di atas tanggal (kiri), baterai di kanan. sideM = jarak kiri/kanan (px). */
    private fun mockInfoRow(k: Float, sideM: Int): LinearLayout? {
        val inDigital = Prefs.placement(this, Prefs.ITEM_DIGITAL) == Prefs.PL_ROW
        val inDate = Prefs.placement(this, Prefs.ITEM_DATE) == Prefs.PL_ROW
        val inBatt = Prefs.placement(this, Prefs.ITEM_BATT) == Prefs.PL_ROW
        if (!inDigital && !inDate && !inBatt) return null
        val density = resources.displayMetrics.density
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER
        val vp = (2f * k * density + 0.5f).toInt()
        row.setPadding(sideM, vp, sideM, vp)
        if (inDigital || inDate) {
            val left = LinearLayout(this)
            left.orientation = LinearLayout.VERTICAL
            left.gravity = Gravity.CENTER_HORIZONTAL
            if (inDigital) left.addView(mockItem(Prefs.ITEM_DIGITAL, k), LinearLayout.LayoutParams(-2, -2))
            if (inDate) left.addView(mockItem(Prefs.ITEM_DATE, k), LinearLayout.LayoutParams(-2, -2))
            row.addView(left, LinearLayout.LayoutParams(-2, -2))
        }
        if (inBatt) {
            val bv = mockItem(Prefs.ITEM_BATT, k)
            if (inDigital || inDate) bv.setPadding((12f * k * density + 0.5f).toInt(), 0, 0, 0)
            row.addView(bv, LinearLayout.LayoutParams(-2, -2))
        }
        return row
    }

    private fun addSliderRow(parent: LinearLayout, sl: Sl) {
        val label = text("", Color.WHITE, 14f, 14, 0)
        seekLabels[sl.key] = label
        parent.addView(label)

        val sb = SeekBar(this)
        sb.max = sl.max - sl.min
        val cur = Prefs.num(this, sl.key).coerceIn(sl.min, sl.max)
        sb.progress = cur - sl.min
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                val v = progress + sl.min
                Prefs.setNum(this@ConfigActivity, sl.key, v)
                updateSliderLabel(sl, v)
                refresh()
            }

            override fun onStartTrackingTouch(bar: SeekBar?) {}
            override fun onStopTrackingTouch(bar: SeekBar?) {}
        })
        seekBars[sl.key] = sb
        parent.addView(sb)
        updateSliderLabel(sl, cur)
    }

    private fun updateSliderLabel(sl: Sl, v: Int) {
        seekLabels[sl.key]?.text = sl.label + ": " + v + " " + sl.unit
    }

    private fun addColorRow(parent: LinearLayout, key: String, label: String) {
        parent.addView(text(label, Color.WHITE, 14f, 14, 4))

        val hs = HorizontalScrollView(this)
        hs.isHorizontalScrollBarEnabled = false
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL

        val list = ArrayList<Sw>()
        for (cl in palette) {
            val colInt = cl.toInt()
            val v = View(this)
            val lp = LinearLayout.LayoutParams(dp(34), dp(34))
            lp.setMargins(dp(3), dp(3), dp(3), dp(3))
            v.layoutParams = lp
            v.setOnClickListener { setColor(key, colInt, false) }
            row.addView(v)
            list.add(Sw(v, colInt))
        }
        swatches[key] = list
        hs.addView(row)
        parent.addView(hs)

        val et = EditText(this)
        et.setText(hex(Prefs.color(this, key)))
        et.setTextColor(Color.WHITE)
        et.textSize = 14f
        et.inputType = InputType.TYPE_CLASS_TEXT or
            InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS or
            InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
        et.filters = arrayOf(InputFilter.LengthFilter(9))
        et.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (silent) return
                val parsed = parseHex(s?.toString() ?: "") ?: return
                setColor(key, parsed, true)
            }
        })
        fields[key] = et
        parent.addView(et)
    }

    /** Samakan kolom hex dan penanda warna dengan nilai tersimpan, tanpa menyimpan apa pun. */
    private fun syncColorUi(key: String) {
        silent = true
        fields[key]?.setText(hex(Prefs.color(this, key)))
        silent = false
        updateSwatches(key)
    }

    private fun setColor(key: String, color: Int, fromField: Boolean) {
        Prefs.setColor(this, key, color)
        // warna ring terisi yang belum diatur sendiri ikut berubah bersama warna baterai
        if (key == Prefs.BATT) syncColorUi(Prefs.C_RING_FILL)
        if (!fromField) {
            silent = true
            fields[key]?.setText(hex(color))
            silent = false
        }
        updateSwatches(key)
        refresh()
    }

    private fun updateSwatches(key: String) {
        val cur = Prefs.color(this, key)
        for (sw in swatches[key] ?: return) {
            val selected = sw.color == cur
            val gd = GradientDrawable()
            gd.shape = GradientDrawable.OVAL
            gd.setColor(sw.color)
            gd.setStroke(
                if (selected) dp(3) else dp(1),
                if (selected) 0xFF4FC3F7.toInt() else 0xFF666666.toInt()
            )
            sw.view.background = gd
        }
    }

    private fun refresh() {
        rebuildMock()
        JamWidget.updateAll(this)
    }

    private fun hex(color: Int): String = String.format("#%06X", color and 0xFFFFFF)

    private fun parseHex(raw: String): Int? {
        val s = raw.trim().removePrefix("#")
        return try {
            when (s.length) {
                6 -> (0xFF000000L or s.toLong(16)).toInt()
                8 -> s.toLong(16).toInt()
                else -> null
            }
        } catch (e: NumberFormatException) {
            null
        }
    }
}
