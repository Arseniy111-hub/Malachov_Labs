package pr1

import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.Graphics2D
import java.awt.Rectangle
import java.awt.RenderingHints
import java.awt.Stroke
import java.awt.geom.Ellipse2D
import java.awt.geom.Line2D
import java.awt.geom.Path2D
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

class PlotRenderer(
    private val problem: LinearProblem,
    private val vertices: List<List<Fraction>>,
    private val vertexNames: List<String>,
    private val optimum: List<Fraction>,
    private val optimumValue: Fraction,
) {
    private class Entry(val text: String, val color: Color, val stroke: Stroke? = null, val fill: Color? = null)

    private val size = 900
    private val left = 90
    private val top = 60
    private val side = 760
    private val font = Font(Font.SANS_SERIF, Font.PLAIN, 18)
    private val lineColors = listOf(Color(31, 119, 180), Color(255, 127, 14), Color(44, 160, 44))
    private val red = Color(214, 39, 40)
    private val regionColor = Color(210, 210, 210)
    private val dashed = BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, floatArrayOf(10f, 6f), 0f)
    private val step: Double
    private val range: Double

    init {
        val reach = problem.a.indices.mapNotNull { i ->
            problem.a[i].filter { it.isPositive }.minOfOrNull { problem.b[i].toDouble() / it.toDouble() }
        }.maxOrNull() ?: 1.0
        val extent = maxOf(reach, vertices.flatten().maxOfOrNull { it.toDouble() } ?: 0.0) * 1.1
        step = niceStep(extent / 6)
        range = ceil(extent / step) * step
    }

    fun renderSolution(file: File, title: String) = render(file, title) { g ->
        g.clip = plotArea()
        g.color = red
        g.stroke = dashed
        drawLine(g, problem.c[0].toDouble(), problem.c[1].toDouble(), optimumValue.toDouble())
        g.clip = null
        drawGradient(g)
        drawVertices(g)
        listOf(
            Entry("f = $optimumValue (линия уровня)", red, dashed),
            Entry("c = (${problem.c[0]}; ${problem.c[1]})", Color.BLACK, BasicStroke(1.5f)),
        )
    }

    fun renderPath(file: File, title: String, path: List<List<Fraction>>) = render(file, title) { g ->
        val points = path.map { px(it[0].toDouble()) to py(it[1].toDouble()) }
        g.color = red
        g.stroke = BasicStroke(2.5f)
        points.zipWithNext().filter { (a, b) -> a != b }.forEach { (a, b) ->
            arrow(g, a.first, a.second, b.first, b.second, 16.0)
        }
        drawVertices(g)
        val names = path.joinToString(" → ") { p -> vertexNames.getOrNull(vertices.indexOf(p)) ?: "?" }
        listOf(Entry("путь: $names", red, BasicStroke(2.5f)))
    }

    private fun render(file: File, title: String, content: (Graphics2D) -> List<Entry>) {
        val image = BufferedImage(size, size, BufferedImage.TYPE_INT_RGB)
        val g = image.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        g.color = Color.WHITE
        g.fillRect(0, 0, size, size)
        g.font = font
        drawGrid(g)
        drawRegion(g)
        g.clip = plotArea()
        problem.a.indices.forEach { drawConstraint(g, it) }
        g.clip = null
        val entries = constraintEntries() + Entry("допустимая область", Color.GRAY, fill = regionColor) + content(g)
        g.color = Color.BLACK
        g.stroke = BasicStroke(1.5f)
        g.draw(plotArea())
        drawLegend(g, entries)
        g.color = Color.BLACK
        g.font = font
        g.drawString(title, (size - g.fontMetrics.stringWidth(title)) / 2f, 38f)
        g.dispose()
        file.parentFile?.mkdirs()
        ImageIO.write(image, "png", file)
    }

    private fun plotArea() = Rectangle(left, top, side, side)

    private fun niceStep(raw: Double): Double {
        val power = 10.0.pow(floor(log10(raw)))
        return listOf(1.0, 2.0, 5.0, 10.0).map { it * power }.first { it >= raw }
    }

    private fun px(x: Double) = left + x / range * side
    private fun py(y: Double) = top + side - y / range * side

    private fun drawGrid(g: Graphics2D) {
        val metrics = g.fontMetrics
        for (k in 0..(range / step).roundToInt()) {
            val v = k * step
            g.color = Color(230, 230, 230)
            g.stroke = BasicStroke(1f)
            g.draw(Line2D.Double(px(v), py(0.0), px(v), py(range)))
            g.draw(Line2D.Double(px(0.0), py(v), px(range), py(v)))
            g.color = Color.BLACK
            val label = if (v % 1.0 == 0.0) v.toInt().toString() else "%.1f".format(v)
            g.drawString(label, (px(v) - metrics.stringWidth(label) / 2.0).toFloat(), (py(0.0) + 24).toFloat())
            g.drawString(label, (px(0.0) - metrics.stringWidth(label) - 8).toFloat(), (py(v) + 6).toFloat())
        }
        g.drawString("x₁", (px(range / 2) - 8).toFloat(), (py(0.0) + 52).toFloat())
        g.drawString("x₂", (px(0.0) - 70).toFloat(), (py(range / 2) + 6).toFloat())
    }

    private fun drawRegion(g: Graphics2D) {
        if (vertices.size < 3) return
        val path = Path2D.Double()
        vertices.forEachIndexed { k, p ->
            val x = px(p[0].toDouble())
            val y = py(p[1].toDouble())
            if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.closePath()
        g.color = regionColor
        g.fill(path)
    }

    private fun drawLine(g: Graphics2D, a1: Double, a2: Double, b: Double) {
        if (a2 != 0.0) {
            g.draw(Line2D.Double(px(-range), py((b + a1 * range) / a2), px(2 * range), py((b - 2 * a1 * range) / a2)))
        } else {
            g.draw(Line2D.Double(px(b / a1), py(-range), px(b / a1), py(2 * range)))
        }
    }

    private fun pointOnLine(a1: Double, a2: Double, b: Double, fraction: Double): Pair<Double, Double> {
        val xCut = b / a1
        val yCut = b / a2
        val from = maxOf(0.0, 1 - range / xCut)
        val to = minOf(1.0, range / yCut)
        val t = from + fraction * (to - from)
        return xCut * (1 - t) to yCut * t
    }

    private fun drawConstraint(g: Graphics2D, i: Int) {
        val (a1, a2) = problem.a[i].map { it.toDouble() }
        val b = problem.b[i].toDouble()
        val norm = hypot(a1, a2)
        g.color = lineColors[i % lineColors.size]
        g.stroke = BasicStroke(2f)
        drawLine(g, a1, a2, b)
        val (x, y) = pointOnLine(a1, a2, b, 0.75)
        g.stroke = BasicStroke(1.5f)
        arrow(g, px(x), py(y), px(x) - 30 * a1 / norm, py(y) + 30 * a2 / norm, 9.0)
        g.drawString("(${i + 1})", (px(x) + 12 * a1 / norm + 4).toFloat(), (py(y) - 12 * a2 / norm).toFloat())
    }

    private fun drawGradient(g: Graphics2D) {
        val (c1, c2) = problem.c.map { it.toDouble() }
        val scale = 0.2 * range / hypot(c1, c2)
        g.color = Color.BLACK
        g.stroke = BasicStroke(1.5f)
        arrow(g, px(0.0), py(0.0), px(c1 * scale), py(c2 * scale), 12.0)
        g.drawString("c", (px(c1 * scale) + 8).toFloat(), (py(c2 * scale) + 4).toFloat())
    }

    private fun drawVertices(g: Graphics2D) {
        if (vertices.isEmpty()) return
        val cx = vertices.sumOf { it[0].toDouble() } / vertices.size
        val cy = vertices.sumOf { it[1].toDouble() } / vertices.size
        val metrics = g.fontMetrics
        vertices.forEachIndexed { k, p ->
            val x = p[0].toDouble()
            val y = p[1].toDouble()
            val radius = if (p == optimum) 6.0 else 4.0
            g.color = if (p == optimum) red else Color.BLACK
            g.fill(Ellipse2D.Double(px(x) - radius, py(y) - radius, 2 * radius, 2 * radius))
            g.color = Color.BLACK
            val label = "${vertexNames[k]}(${p[0]}; ${p[1]})"
            val dx = x - cx
            val dy = y - cy
            val distance = hypot(dx, dy).takeIf { it > 0 } ?: 1.0
            val labelWidth = metrics.stringWidth(label)
            val lx = (px(x) + 14 * dx / distance - if (dx < 0) labelWidth else 0)
                .coerceIn(left + 4.0, left + side - labelWidth - 4.0)
            val ly = (py(y) - 14 * dy / distance + if (dy < 0) metrics.ascent else 0)
                .coerceIn(top + metrics.ascent + 4.0, top + side - 6.0)
            g.drawString(label, lx.toFloat(), ly.toFloat())
        }
    }

    private fun constraintEntries() = problem.a.indices.map { i ->
        val text = "(${i + 1}) ${problem.constraintText(i, unicode = true)}"
        Entry(text, lineColors[i % lineColors.size], BasicStroke(2f))
    }

    private fun drawLegend(g: Graphics2D, entries: List<Entry>) {
        g.font = Font(Font.SANS_SERIF, Font.PLAIN, 16)
        val metrics = g.fontMetrics
        val rowHeight = 24
        val boxWidth = entries.maxOf { metrics.stringWidth(it.text) } + 62
        val boxHeight = entries.size * rowHeight + 10
        val x0 = left + side - boxWidth - 10
        val y0 = top + 10
        g.color = Color.WHITE
        g.fillRect(x0, y0, boxWidth, boxHeight)
        g.color = Color(160, 160, 160)
        g.stroke = BasicStroke(1f)
        g.drawRect(x0, y0, boxWidth, boxHeight)
        entries.forEachIndexed { k, entry ->
            val y = y0 + 5 + k * rowHeight + rowHeight / 2
            val fill = entry.fill
            if (fill != null) {
                g.color = fill
                g.fillRect(x0 + 10, y - 7, 34, 14)
            } else {
                g.color = entry.color
                g.stroke = entry.stroke ?: BasicStroke(2f)
                g.drawLine(x0 + 10, y, x0 + 44, y)
            }
            g.color = Color.BLACK
            g.drawString(entry.text, x0 + 52, y + metrics.ascent / 2 - 2)
        }
    }

    private fun arrow(g: Graphics2D, x1: Double, y1: Double, x2: Double, y2: Double, head: Double) {
        val length = hypot(x2 - x1, y2 - y1)
        val ux = (x2 - x1) / length
        val uy = (y2 - y1) / length
        g.draw(Line2D.Double(x1, y1, x2 - ux * head * 0.6, y2 - uy * head * 0.6))
        val path = Path2D.Double()
        path.moveTo(x2, y2)
        path.lineTo(x2 - head * ux + head * 0.4 * uy, y2 - head * uy - head * 0.4 * ux)
        path.lineTo(x2 - head * ux - head * 0.4 * uy, y2 - head * uy + head * 0.4 * ux)
        path.closePath()
        g.fill(path)
    }
}
