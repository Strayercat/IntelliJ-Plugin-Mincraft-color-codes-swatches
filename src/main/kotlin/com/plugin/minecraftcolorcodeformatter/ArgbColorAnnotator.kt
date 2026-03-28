package com.plugin.minecraftcolorcodeformatter

import com.intellij.lang.annotation.AnnotationHolder
import com.intellij.lang.annotation.Annotator
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.editor.markup.GutterIconRenderer
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiElement
import com.intellij.psi.JavaTokenType
import com.intellij.psi.impl.source.tree.java.PsiJavaTokenImpl
import java.awt.Color

class ArgbColorAnnotator : Annotator {

    override fun annotate(element: PsiElement, holder: AnnotationHolder) {
        if (element !is PsiJavaTokenImpl) return
        if (element.tokenType != JavaTokenType.INTEGER_LITERAL) return

        val text = element.text
        if (!text.startsWith("0x", ignoreCase = true)) return
        val hex = text.substring(2)

        val color = try {
            when (hex.length) {
                8 -> {
                    val value = java.lang.Long.decode(text)
                    val a = ((value shr 24) and 0xFF).toInt()
                    val r = ((value shr 16) and 0xFF).toInt()
                    val g = ((value shr  8) and 0xFF).toInt()
                    val b = ( value         and 0xFF).toInt()
                    @Suppress("UseJBColor") Color(r, g, b, a)
                }
                6 -> {
                    val value = java.lang.Long.decode(text)
                    val r = ((value shr 16) and 0xFF).toInt()
                    val g = ((value shr  8) and 0xFF).toInt()
                    val b = ( value         and 0xFF).toInt()
                    @Suppress("UseJBColor") Color(r, g, b, 255)
                }
                else -> return
            }
        } catch (e: NumberFormatException) {
            return
        }

        val project = element.project
        val vFile = element.containingFile?.virtualFile ?: return
        val hexLength = hex.length
        var currentRange = element.textRange

        holder.newSilentAnnotation(HighlightSeverity.INFORMATION)
            .gutterIconRenderer(object : GutterIconRenderer() {

                override fun getIcon() = ColorIcon(color)

                override fun getClickAction() = object : AnAction() {
                    override fun actionPerformed(e: AnActionEvent) {
                        val document = FileDocumentManager.getInstance()
                            .getDocument(vFile) ?: return

                        val parentComponent = e.getData(CommonDataKeys.EDITOR)
                            ?.contentComponent
                            ?: javax.swing.JOptionPane.getRootFrame()

                        val newColor = com.intellij.ui.ColorPicker.showDialog(
                            parentComponent,
                            "Pick Color",
                            color,
                            false,
                            null,
                            false
                        ) ?: return

                        val newText = formatColor(newColor, hexLength)
                        WriteCommandAction.runWriteCommandAction(project) {
                            document.replaceString(
                                currentRange.startOffset,
                                currentRange.endOffset,
                                newText
                            )
                            currentRange = TextRange(
                                currentRange.startOffset,
                                currentRange.startOffset + newText.length
                            )
                        }
                    }
                }

                override fun isNavigateAction() = true
                override fun getTooltipText() = "Click to edit color"
                override fun equals(other: Any?) =
                    other is GutterIconRenderer && hashCode() == other.hashCode()
                override fun hashCode() = currentRange.startOffset
            })
            .create()
    }

    private fun formatColor(color: Color, hexLength: Int): String {
        return if (hexLength == 6) {
            "0x${color.red.toString(16).padStart(2, '0')}${color.green.toString(16).padStart(2, '0')}${color.blue.toString(16).padStart(2, '0')}".uppercase()
        } else {
            val value = ((color.alpha.toLong() shl 24)
                    or (color.red.toLong()   shl 16)
                    or (color.green.toLong() shl  8)
                    or  color.blue.toLong())
            "0x${value.toString(16).uppercase().padStart(8, '0')}"
        }
    }
}