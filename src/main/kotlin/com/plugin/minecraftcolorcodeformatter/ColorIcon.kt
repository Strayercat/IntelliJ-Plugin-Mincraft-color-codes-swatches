package com.plugin.minecraftcolorcodeformatter

import java.awt.Color
import java.awt.Component
import java.awt.Graphics
import javax.swing.Icon

class ColorIcon(private val color: Color) : Icon {
    override fun getIconWidth() = 12
    override fun getIconHeight() = 12

    override fun paintIcon(c: Component?, g: Graphics, x: Int, y: Int) {
        g.color = color
        g.fillRect(x, y, 12, 12)
        g.color = Color.DARK_GRAY
        g.drawRect(x, y, 11, 11)
    }
}