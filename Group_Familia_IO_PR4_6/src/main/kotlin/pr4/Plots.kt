package pr4

import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.GraphicsEnvironment
import java.awt.RenderingHints
import java.awt.geom.Path2D
import java.awt.image.BufferedImage
import java.io.File
import java.util.Locale
import javax.imageio.ImageIO
import javax.swing.JFrame
import javax.swing.JPanel
import javax.swing.JTabbedPane
import javax.swing.SwingUtilities
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object Plots {
    private val ink = Color(33, 40, 52)
    private val blue = Color(31, 86, 159)
    private val orange = Color(168, 67, 16)
    private val green = Color(17, 113, 95)
    private val gray = Color(151, 161, 176)

    fun contours(file: File, f: Quadratic, runs: List<Descent>) = draw(file, 1200, 850) { g ->
        val center = f.minimum
        val plane = Plane(g, 110, 110, 800, 645, center.x - 5, center.x + 5, center.y - 4, center.y + 4)
        title(g, "Линии уровня и траектории спуска")
        plane.axes("x₁", "x₂", 5, 4)
        val levels = listOf(0.25, 1.0, 4.0, 9.0, 16.0, 25.0)
        for (level in levels) {
            val ellipse = (0..240).map { i ->
                val angle = 2 * PI * i / 240
                val v = sqrt(level / (f.b - f.c * f.c / f.a)) * sin(angle)
                val u = sqrt(level / f.a) * cos(angle) - f.c / f.a * v
                center + Point(u, v)
            }
            plane.line(ellipse, gray, 1.7f)
        }
        val choices = listOf(1 to blue, 3 to orange, 4 to green)
        for ((i, color) in choices) {
            val path = runs[i].history.map { it.point }
            plane.line(path, color, 3.7f)
            plane.dot(path.first(), color, 8)
            if (path.size > 2) plane.arrow(path[1], path[2], color)
        }
        plane.dot(center, ink, 7)
        legend(g, 948, 170, choices.map { (i, color) -> color to "Запуск ${i + 1}" } + (ink to "Минимум"))
        g.color = ink
        g.drawString("Старт: цветная точка", 948, 335)
        g.drawString("Шаг α = 0,1", 948, 368)
        g.drawString("Уровни f:", 948, 422)
        g.drawString("0,25 / 1 / 4 / 9 / 16 / 25", 948, 455)
    }

    fun progress(file: File, runs: List<Descent>) = draw(file, 1600, 730) { g ->
        title(g, "Значение функции по итерациям")
        val near = runs.take(2).map { it.history }
        val far = runs[2].history.take(21).filter { it.value.isFinite() }
        val nearHigh = ceil(near.maxOf { seq -> log10(seq.first().value) })
        val nearLow = floor(near.minOf { seq -> log10(seq.last().value.coerceAtLeast(1e-20)) })
        val farHigh = ceil(far.maxOf { log10(it.value.coerceAtLeast(1e-20)) })
        val farLow = floor(far.minOf { log10(it.value.coerceAtLeast(1e-20)) })
        val kNear = ceil(near.maxOf { it.last().k } / 50.0) * 50
        val kFar = ceil(far.last().k / 5.0) * 5
        val left = Plane(g, 125, 140, 600, 460, 0.0, kNear, nearLow, nearHigh)
        val right = Plane(g, 920, 140, 600, 460, 0.0, kFar, farLow, farHigh)
        left.axes("Итерация k", "log₁₀ f", 5, 5)
        right.axes("Итерация k", "log₁₀ f", 5, 5)
        fun logPath(states: List<State>) = states.map { Point(it.k.toDouble(), log10(it.value.coerceAtLeast(1e-20))) }
        left.line(logPath(near[0]), blue, 3.7f)
        left.line(logPath(near[1]), green, 3.7f)
        right.line(logPath(far), orange, 3.7f)
        legend(g, 200, 180, listOf(blue to "1: α = 0,01", green to "2: α = 0,1"))
        legend(g, 960, 180, listOf(orange to "3: α = 0,6, k ≤ 20"))
    }

    fun regression(file: File, sse: LeastSquares, beta: Point) = draw(file, 1200, 730) { g ->
        title(g, "Наблюдения и прямая градиентного спуска")
        val xMin = -2.5
        val xMax = 3.5
        val endpoints = listOf(Point(xMin, sse.predict(beta, xMin)), Point(xMax, sse.predict(beta, xMax)))
        val allY = sse.data.map { it.y } + endpoints.map { it.y }
        val plane = Plane(g, 115, 120, 980, 505, xMin, xMax, floor(allY.min()), ceil(allY.max()))
        plane.axes("Вход w", "Отклик y", 6, 5)
        plane.line(endpoints, blue, 3.6f)
        for ((w, y) in sse.data) plane.dot(Point(w, y), orange, 8)
        legend(g, 670, if (beta.x >= 0) 525 else 175, listOf(orange to "Наблюдения", blue to "Подобранная прямая"))
    }

    fun showPlots(contours: BufferedImage, progress: BufferedImage, regression: BufferedImage) {
        if (GraphicsEnvironment.isHeadless()) {
            println("JVM запущена без графического интерфейса. Откройте PNG по путям выше.")
            return
        }

        SwingUtilities.invokeLater {
            val tabs = JTabbedPane()
            tabs.addTab("1. Траектории спуска", PlotPanel(contours))
            tabs.addTab("2. Значение функции", PlotPanel(progress))
            tabs.addTab("3. Линейная модель", PlotPanel(regression))

            val screen = GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
            val window = JFrame("ЛР 4 — Градиентный спуск")
            window.defaultCloseOperation = JFrame.DISPOSE_ON_CLOSE
            window.contentPane = tabs
            window.setSize(minOf(1280, screen.width * 9 / 10), minOf(920, screen.height * 9 / 10))
            window.setLocationRelativeTo(null)
            window.isVisible = true
            window.toFront()
            println("Открыто окно «${window.title}» с тремя вкладками. Закройте его для завершения программы.")
        }
    }

    private class PlotPanel(private val image: BufferedImage) : JPanel() {
        init {
            background = Color.WHITE
        }

        override fun paintComponent(g: Graphics) {
            super.paintComponent(g)
            val scale = minOf(width.toDouble() / image.width, height.toDouble() / image.height)
            val w = (image.width * scale).roundToInt()
            val h = (image.height * scale).roundToInt()
            val graphics = g as Graphics2D
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
            graphics.drawImage(image, (width - w) / 2, (height - h) / 2, w, h, null)
        }
    }

    private fun draw(file: File, width: Int, height: Int, paint: (Graphics2D) -> Unit): BufferedImage {
        val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        val g = image.createGraphics()
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
            g.color = Color.WHITE
            g.fillRect(0, 0, width, height)
            g.font = Font("SansSerif", Font.PLAIN, 20)
            paint(g)
        } finally {
            g.dispose()
        }
        check(ImageIO.write(image, "png", file))
        return image
    }

    private fun title(g: Graphics2D, label: String) {
        val font = g.font
        g.font = font.deriveFont(Font.BOLD, 30f)
        g.color = ink
        g.drawString(label, 110, 56)
        g.font = font
    }

    private fun legend(g: Graphics2D, x: Int, y: Int, labels: List<Pair<Color, String>>) {
        labels.forEachIndexed { i, (color, label) ->
            val baseline = y + 34 * i
            g.color = color
            g.fillRect(x, baseline - 9, 29, 5)
            g.color = ink
            g.drawString(label, x + 40, baseline)
        }
    }

    private class Plane(
        val g: Graphics2D, val left: Int, val top: Int, val width: Int, val height: Int,
        val xMin: Double, val xMax: Double, val yMin: Double, val yMax: Double
    ) {
        private fun px(x: Double) = left + width * (x - xMin) / (xMax - xMin)
        private fun py(y: Double) = top + height * (yMax - y) / (yMax - yMin)

        fun axes(xLabel: String, yLabel: String, xTicks: Int, yTicks: Int) {
            g.stroke = BasicStroke(1f)
            fun tick(value: Double) = String.format(Locale.ROOT, "%.1f", value).removeSuffix(".0").replace('.', ',')
            for (i in 0..xTicks) {
                val x = left + width * i / xTicks
                g.color = Color(224, 228, 234)
                g.drawLine(x, top, x, top + height)
                g.color = ink
                val label = tick(xMin + (xMax - xMin) * i / xTicks)
                g.drawString(label, x - g.fontMetrics.stringWidth(label) / 2, top + height + 28)
            }
            for (i in 0..yTicks) {
                val y = top + height - height * i / yTicks
                g.color = Color(224, 228, 234)
                g.drawLine(left, y, left + width, y)
                g.color = ink
                val label = tick(yMin + (yMax - yMin) * i / yTicks)
                g.drawString(label, left - g.fontMetrics.stringWidth(label) - 13, y + 7)
            }
            g.color = ink
            g.drawRect(left, top, width, height)
            g.drawString(yLabel, left - 10, top - 17)
            g.drawString(xLabel, left + (width - g.fontMetrics.stringWidth(xLabel)) / 2, top + height + 60)
        }

        fun line(points: List<Point>, color: Color, weight: Float) {
            if (points.isEmpty()) return
            val clip = g.clip
            g.clipRect(left, top, width + 1, height + 1)
            val path = Path2D.Double()
            path.moveTo(px(points.first().x), py(points.first().y))
            for (p in points.drop(1)) path.lineTo(px(p.x), py(p.y))
            g.stroke = BasicStroke(weight, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
            g.color = color
            g.draw(path)
            g.clip = clip
        }

        fun dot(p: Point, color: Color, radius: Int) {
            g.color = color
            g.fillOval(px(p.x).toInt() - radius, py(p.y).toInt() - radius, 2 * radius, 2 * radius)
        }

        fun arrow(from: Point, to: Point, color: Color) {
            val dx = px(to.x) - px(from.x)
            val dy = py(to.y) - py(from.y)
            val length = hypot(dx, dy)
            if (length < 15) return
            val x = px(to.x)
            val y = py(to.y)
            val ux = dx / length
            val uy = dy / length
            g.color = color
            g.fillPolygon(
                intArrayOf(x.toInt(), (x - 14 * ux + 6 * uy).toInt(), (x - 14 * ux - 6 * uy).toInt()),
                intArrayOf(y.toInt(), (y - 14 * uy - 6 * ux).toInt(), (y - 14 * uy + 6 * ux).toInt()), 3
            )
        }
    }
}
