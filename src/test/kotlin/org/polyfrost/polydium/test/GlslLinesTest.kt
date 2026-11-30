package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.GlslLines

class GlslLinesTest {
    @Test
    fun `joins continued lines and keeps the line count`() {
        assertEquals("#define F(x)  vec4(x)\n\nend", GlslLines.joinContinuations("#define F(x) \\\n vec4(x)\nend"))
        assertEquals("a b\n\n", GlslLines.joinContinuations("a \\\r\nb\n"))
        assertEquals("a", GlslLines.joinContinuations("a\\\n"))
    }

    @Test
    fun `leaves comments on their own lines`() {
        assertEquals("// art \\\nfloat q;\n", GlslLines.joinContinuations("// art \\\nfloat q;\n"))
        assertEquals("/* a \n b */ c\n", GlslLines.joinContinuations("/* a \\\n b */ c\n"))
    }
}
