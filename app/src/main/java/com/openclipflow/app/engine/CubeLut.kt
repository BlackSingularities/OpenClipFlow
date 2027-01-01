package com.openclipflow.app.engine

import com.openclipflow.app.tr

/** Tablica kolorów .cube (3D LUT) w układzie [czerwony][zielony][niebieski] → ARGB. */
object CubeLut {
    const val MAX_FILE_BYTES = 16 * 1024 * 1024

    fun parse(text: String): Array<Array<IntArray>> {
        var n = 0
        var index = 0
        var min = floatArrayOf(0f, 0f, 0f)
        var max = floatArrayOf(1f, 1f, 1f)
        var cube = emptyArray<Array<IntArray>>()
        text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.forEach { line ->
            val f = line.split(' ', '\t').filter { it.isNotEmpty() }
            when {
                f[0] == "LUT_3D_SIZE" -> {
                    n = f.getOrNull(1)?.toIntOrNull() ?: 0
                    require(n in 2..65) { tr("Nieobsługiwany rozmiar LUT", "Unsupported LUT size") }
                    cube = Array(n) { Array(n) { IntArray(n) } }
                }
                f[0] == "LUT_1D_SIZE" -> error(tr("Obsługiwane są tylko LUT-y 3D", "Only 3D LUTs are supported"))
                f[0] == "DOMAIN_MIN" -> min = triple(f.drop(1))
                f[0] == "DOMAIN_MAX" -> max = triple(f.drop(1))
                f[0][0].isLetter() -> Unit // TITLE i inne opisy
                else -> {
                    require(n > 0 && index < n * n * n) { tr("Uszkodzony plik LUT", "Damaged LUT file") }
                    val c = triple(f)
                    // W pliku najszybciej zmienia się czerwony, najwolniej niebieski.
                    cube[index % n][index / n % n][index / (n * n)] = argb(c[0], c[1], c[2])
                    index++
                }
            }
        }
        require(n > 0 && index == n * n * n) { tr("Uszkodzony plik LUT", "Damaged LUT file") }
        require(min.all { it == 0f } && max.all { it == 1f }) { tr("Nieobsługiwany zakres LUT", "Unsupported LUT range") }
        return cube
    }

    /** LUT wymieszany z obrazem bez zmian; [strength] 1 = pełny efekt. */
    fun blend(cube: Array<Array<IntArray>>, strength: Float): Array<Array<IntArray>> {
        if (strength >= 0.999f) return cube
        val n = cube.size
        val m = (n - 1).toFloat()
        fun mix(id: Float, v: Int) = id + (v / 255f - id) * strength
        return Array(n) { r -> Array(n) { g -> IntArray(n) { b ->
            val v = cube[r][g][b]
            argb(mix(r / m, v shr 16 and 255), mix(g / m, v shr 8 and 255), mix(b / m, v and 255))
        } } }
    }

    private fun triple(f: List<String>): FloatArray {
        val v = f.mapNotNull { it.toFloatOrNull()?.takeIf(Float::isFinite) }
        require(v.size == 3) { tr("Uszkodzony plik LUT", "Damaged LUT file") }
        return v.toFloatArray()
    }

    private fun argb(r: Float, g: Float, b: Float): Int {
        fun c(v: Float) = (v.coerceIn(0f, 1f) * 255f + 0.5f).toInt()
        return (255 shl 24) or (c(r) shl 16) or (c(g) shl 8) or c(b)
    }
}
