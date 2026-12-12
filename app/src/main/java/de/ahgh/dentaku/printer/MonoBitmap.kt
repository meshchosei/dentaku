package de.ahgh.dentaku.printer

/** Nach unten wachsendes 1-Bit-Raster (`true` = schwarzer Punkt) für den Thermodruck. */
class MonoBitmap(val width: Int) {
    private val rows = ArrayList<BooleanArray>()

    val height: Int get() = rows.size

    fun row(y: Int): BooleanArray = rows[y]

    operator fun get(x: Int, y: Int): Boolean = y in 0 until height && x in 0 until width && rows[y][x]

    fun ensureHeight(h: Int) {
        while (rows.size < h) rows.add(BooleanArray(width))
    }

    /** Hängt [n] weiße Zeilen an. */
    fun feed(n: Int) = ensureHeight(height + n)

    fun set(x: Int, y: Int) {
        if (x !in 0 until width || y < 0) return
        ensureHeight(y + 1)
        rows[y][x] = true
    }

    fun fillRect(x: Int, y: Int, w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        ensureHeight(y + h)
        for (yy in y.coerceAtLeast(0) until y + h) for (xx in x.coerceAtLeast(0) until (x + w).coerceAtMost(width)) rows[yy][xx] = true
    }

    /** Kopiert die schwarzen Punkte von [src] an ([x], [y]); was rechts übersteht, wird abgeschnitten. */
    fun draw(src: MonoBitmap, x: Int, y: Int) {
        for (sy in 0 until src.height) {
            val r = src.row(sy)
            for (sx in r.indices) if (r[sx]) set(x + sx, y + sy)
        }
        ensureHeight(y + src.height)
    }

    /** Ausgefüllter Kreis bzw. Ring (Strichstärke [stroke]) um ([cx], [cy]). */
    fun circle(cx: Int, cy: Int, r: Int, stroke: Int? = null) {
        val outer = r * r
        val inner = stroke?.let { (r - it).coerceAtLeast(0).let { i -> i * i } } ?: -1
        for (dy in -r..r) for (dx in -r..r) {
            val d = dx * dx + dy * dy
            if (d <= outer && d > inner) set(cx + dx, cy + dy)
        }
    }
}
