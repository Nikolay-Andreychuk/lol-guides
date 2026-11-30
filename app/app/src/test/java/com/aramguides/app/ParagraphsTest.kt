package com.aramguides.app

import com.aramguides.app.ui.paragraphs
import org.junit.Assert.assertEquals
import org.junit.Test

class ParagraphsTest {
    @Test fun blankLine() = assertEquals(listOf("Что делает.", "Как применять."), paragraphs("Что делает.\n\nКак применять."))

    @Test fun singleLineBreak() = assertEquals(listOf("Что делает.", "Как применять."), paragraphs("Что делает.\nКак применять."))

    @Test fun oneParagraph() = assertEquals(listOf("Один абзац {Q}."), paragraphs("  Один абзац {Q}.  "))
}
