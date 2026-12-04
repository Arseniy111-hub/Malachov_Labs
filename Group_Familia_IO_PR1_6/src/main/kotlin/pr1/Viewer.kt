package pr1

import java.awt.GraphicsEnvironment
import java.awt.Image
import java.awt.Toolkit
import java.io.File
import javax.imageio.ImageIO
import javax.swing.ImageIcon
import javax.swing.JFrame
import javax.swing.JLabel
import javax.swing.JTabbedPane
import javax.swing.SwingUtilities
import javax.swing.WindowConstants

fun showPlots(title: String, plots: List<Pair<String, File>>) {
    if (GraphicsEnvironment.isHeadless()) return
    SwingUtilities.invokeLater {
        val screen = Toolkit.getDefaultToolkit().screenSize
        val tabs = JTabbedPane()
        plots.forEach { (name, file) ->
            val image = ImageIO.read(file)
            val scale = minOf(1.0, (screen.height - 160.0) / image.height, (screen.width - 80.0) / image.width)
            val width = (image.width * scale).toInt()
            val height = (image.height * scale).toInt()
            tabs.addTab(name, JLabel(ImageIcon(image.getScaledInstance(width, height, Image.SCALE_SMOOTH))))
        }
        JFrame(title).apply {
            defaultCloseOperation = WindowConstants.EXIT_ON_CLOSE
            contentPane.add(tabs)
            pack()
            setLocationRelativeTo(null)
            isVisible = true
        }
    }
}
