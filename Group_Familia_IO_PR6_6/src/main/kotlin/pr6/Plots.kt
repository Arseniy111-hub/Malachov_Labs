package pr6

import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.Graphics2D
import java.awt.GraphicsEnvironment
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import javax.swing.ImageIcon
import javax.swing.JFrame
import javax.swing.JLabel
import javax.swing.JScrollPane
import javax.swing.JTabbedPane
import javax.swing.SwingUtilities
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

private val blue = Color(24, 91, 150)
private val orange = Color(167, 66, 25)
private val green = Color(32, 113, 79)
private data class Series(val label: String, val values: List<Double>, val color: Color)

private fun panel(g: Graphics2D, offset: Int, width: Int, title: String, axis: String,
                  xLabel: String, xs: List<Int>, series: List<Series>, log: Boolean) {
    val left = offset + 86
    val right = offset + width - 32
    val top = 88
    val bottom = 380
    val values = series.flatMap { it.values }
    val low = if (log) floor(log10(values.min())).toInt() else 0
    val high = if (log) maxOf(low + 1, ceil(log10(values.max())).toInt())
               else ceil(values.max() / 5000).toInt() * 5000
    fun y(v: Double) = bottom - (((if (log) log10(v) else v) - low) * (bottom - top) / (high - low)).roundToInt()
    fun x(v: Int) = left + (v - xs.first()) * (right - left) / (xs.last() - xs.first())
    g.font = Font("SansSerif", Font.BOLD, 21)
    g.color = Color.DARK_GRAY
    g.drawString(title, offset + 18, 30)
    g.font = Font("SansSerif", Font.PLAIN, 16)
    g.drawString(axis, left, 66)
    val tickStep = if (log) 1 else 5000
    for (tick in low..high step tickStep) {
        val value = if (log) 10.0.pow(tick) else tick.toDouble()
        val py = y(value)
        g.color = Color(217,222,228)
        g.drawLine(left,py,right,py)
        g.color = Color.DARK_GRAY
        val label = java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
        g.drawString(label,left - g.fontMetrics.stringWidth(label) - 8,py + 5)
    }
    g.drawLine(left,top,left,bottom)
    g.drawLine(left,bottom,right,bottom)
    for (v in xs) g.drawString(v.toString(),x(v)-8,bottom+23)
    g.drawString(xLabel,left,bottom+50)
    for ((j,s) in series.withIndex()) {
        g.color = s.color
        g.stroke = BasicStroke(3f)
        for (i in xs.indices) {
            if (i > 0) g.drawLine(x(xs[i-1]),y(s.values[i-1]),x(xs[i]),y(s.values[i]))
            g.fillOval(x(xs[i])-5,y(s.values[i])-5,10,10)
        }
        val mark = left + j * 105
        g.drawLine(mark,466,mark+20,466)
        g.drawString(s.label,mark+28,472)
    }
}

fun drawPlots(rows: List<Measurement>, out: File) {
    val byN = rows.filter { it.capacity == 100 }.sortedBy { it.n }
    val byW = rows.filter { it.n == 12 }.sortedBy { it.capacity }
    fun times(data: List<Measurement>) = listOf(Series("ДП",data.map { it.dpUs },blue),
        Series("Перебор",data.map { it.bruteUs },orange))
    val pictures = (1..2).map { number ->
        val width = if (number == 1) 810 else 1120
        val image = BufferedImage(width,495,BufferedImage.TYPE_INT_RGB)
        val g = image.createGraphics()
        try {
            g.color = Color.WHITE
            g.fillRect(0,0,width,image.height)
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            val axis = "Медиана, мкс (логарифмическая шкала)"
            if (number == 1) {
                panel(g,0,width,"Время при W = 100",axis,"Число модулей n",byN.map { it.n },times(byN),true)
            } else {
                val xs = byW.map { it.capacity }
                panel(g,0,width/2,"Время при n = 12",axis,"Вместимость W",xs,times(byW),true)
                panel(g,width/2,width/2,"Память при n = 12","Размер значений, байт","Вместимость W",xs,
                    listOf(Series("Полная таблица",byW.map { it.bytes.toDouble() },green)),false)
            }
        } finally { g.dispose() }
        check(ImageIO.write(image,"png",File(out,"figure_$number.png")))
        image
    }
    if (GraphicsEnvironment.isHeadless()) return
    SwingUtilities.invokeLater {
        val window = JFrame("ЛР 6 — Время и память")
        val tabs = JTabbedPane()
        for ((index,image) in pictures.withIndex()) {
            val label = if (index == 0) "Изменение числа модулей" else "Изменение вместимости"
            tabs.addTab(label,JScrollPane(JLabel(ImageIcon(image))))
        }
        window.contentPane = tabs
        window.defaultCloseOperation = JFrame.DISPOSE_ON_CLOSE
        window.pack()
        val bounds = GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
        window.setSize(minOf(window.width,bounds.width),minOf(window.height,bounds.height))
        window.setLocationRelativeTo(null)
        window.isVisible = true
    }
}
