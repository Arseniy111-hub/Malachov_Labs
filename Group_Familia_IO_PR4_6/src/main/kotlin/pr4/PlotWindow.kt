package pr4

import java.awt.Color
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.GraphicsEnvironment
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import javax.swing.JFrame
import javax.swing.JPanel
import javax.swing.JTabbedPane
import javax.swing.SwingUtilities
import kotlin.math.roundToInt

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
