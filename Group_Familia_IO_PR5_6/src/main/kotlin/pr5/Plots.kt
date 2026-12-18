package pr5

import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.GraphicsEnvironment
import java.awt.RenderingHints
import java.awt.geom.Ellipse2D
import java.awt.geom.Line2D
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import javax.swing.JFrame
import javax.swing.JPanel
import javax.swing.JTabbedPane
import javax.swing.SwingUtilities
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.sqrt

fun drawFigures(m: Model, optimum: Point, upper: Point, history: List<Step>, out: File) {
    val ink = Color(34, 45, 59)
    val blue = Color(29, 94, 151)
    val red = Color(173, 54, 41)
    val green = Color(23, 120, 84)
    val edge = ceil(maxOf(m.target.x, m.target.y, optimum.x, optimum.y, upper.x, upper.y)) + 1
    val scale = 520.0 / edge
    fun px(x: Double) = 80 + x * scale
    fun py(y: Double) = 560 - y * scale
    val images = (1..2).map { figure ->
        val img = BufferedImage(960, 630, BufferedImage.TYPE_INT_RGB)
        val g = img.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.color = Color.WHITE
        g.fillRect(0,0,img.width,img.height)
        g.font = Font("SansSerif",Font.PLAIN,19)
        fun line(a: Point, b: Point, color: Color, width: Float) {
            g.color = color
            g.stroke = BasicStroke(width)
            g.draw(Line2D.Double(px(a.x),py(a.y),px(b.x),py(b.y)))
        }
        fun dot(p: Point, color: Color, diameter: Double) {
            g.color = color
            g.fill(Ellipse2D.Double(px(p.x)-diameter/2,py(p.y)-diameter/2,diameter,diameter))
        }
        for (i in 0..edge.toInt()) {
            val n = i.toDouble()
            line(Point(n,0.0),Point(n,edge),Color.LIGHT_GRAY,1f)
            line(Point(0.0,n),Point(edge,n),Color.LIGHT_GRAY,1f)
            g.color = ink
            g.drawString(i.toString(),px(n).toInt()-5,590)
            g.drawString(i.toString(),48,py(n).toInt()+5)
        }
        g.drawString("x₁",610,562)
        g.drawString("x₂",55,29)
        val oldClip = g.clip
        g.clipRect(80,40,521,521)
        g.stroke = BasicStroke(1.7f)
        for (level in listOf(0.25, 1.0, 2.0, 4.0, 8.0)) {
            val rx = sqrt(level/m.coefficients.a)
            val ry = sqrt(level/m.coefficients.b)
            g.color = Color(137,160,184)
            g.draw(Ellipse2D.Double(px(m.target.x-rx),py(m.target.y+ry),2*rx*scale,2*ry*scale))
        }
        if (figure == 1) {
            line(Point(m.rhs,0.0),Point(m.rhs-m.coefficients.k*edge,edge),blue,3f)
            dot(optimum,green,12.0)
        } else {
            val corners = listOf(Point(0.0,0.0),Point(upper.x,0.0),upper,Point(0.0,upper.y),Point(0.0,0.0))
            for ((a,b) in corners.zipWithNext()) line(a,b,blue,3f)
            for ((a,b) in history.zipWithNext()) line(a.x,b.x,green,5f)
            val s = history.first()
            line(s.x,s.trial,red,2f)
            line(s.trial,s.next,red,2f)
            dot(s.trial,red,9.0)
            dot(s.x,ink,9.0)
            dot(s.next,green,7.0)
            dot(history.last().x,green,11.0)
        }
        dot(m.target,Color(111,64,151),12.0)
        g.clip = oldClip
        val legend = mutableListOf(ink to (if (figure==1) "Модель E" else "Модель R"),
            Color(111,64,151) to "Желаемая точка",
            Color(105,125,147) to "Линии уровня f",
            blue to (if (figure==1) "Допустимая прямая" else "Границы области"),
            green to (if (figure==1) "Условный минимум" else "Спуск к минимуму"))
        if (figure==2) {
            legend.add(ink to "Старт")
            legend.add(red to "Проба и проекция")
        }
        for ((i,item) in legend.withIndex()) {
            g.color = item.first
            g.drawString(item.second,642,100+i*43)
        }
        g.dispose()
        check(ImageIO.write(img, "png", File(out, "figure_$figure.png")))
        img
    }
    if (GraphicsEnvironment.isHeadless()) return

    SwingUtilities.invokeLater {
        val tabs = JTabbedPane()
        tabs.addTab("Модель E", FigurePanel(images[0]))
        tabs.addTab("Модель R", FigurePanel(images[1]))

        val screen = GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
        val window = JFrame("ЛР 5 — Оптимизация с ограничениями")
        window.defaultCloseOperation = JFrame.DISPOSE_ON_CLOSE
        window.contentPane = tabs
        window.setSize(minOf(1050, screen.width * 9 / 10), minOf(760, screen.height * 9 / 10))
        window.setLocationRelativeTo(null)
        window.isVisible = true
        window.toFront()
    }
}

private class FigurePanel(private val image: BufferedImage) : JPanel() {
    init {
        background = Color.WHITE
    }

    override fun paintComponent(g: Graphics) {
        super.paintComponent(g)
        val scale = minOf(width.toDouble() / image.width, height.toDouble() / image.height)
        val imageWidth = (image.width * scale).roundToInt()
        val imageHeight = (image.height * scale).roundToInt()
        val graphics = g as Graphics2D
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
        graphics.drawImage(image, (width - imageWidth) / 2, (height - imageHeight) / 2, imageWidth, imageHeight, null)
    }
}
