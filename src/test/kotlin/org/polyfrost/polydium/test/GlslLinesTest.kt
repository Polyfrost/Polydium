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
    fun `leaves versions with native continuations alone`() {
        val body = "#define F(x) \\\n vec4(x)\n/* a *\\\n/\n"
        assertEquals("#version 450\n$body", GlslLines.joinContinuations("#version 450\n$body"))
        assertEquals("#version 420 core\n$body", GlslLines.joinContinuations("#version 420 core\n$body"))
        assertEquals("#version 330\n#define F(x)  vec4(x)\n\n", GlslLines.joinContinuations("#version 330\n#define F(x) \\\n vec4(x)\n"))
    }

    @Test
    fun `ignores version directives inside comments`() {
        val body = "#define F(x) \\\n vec4(x)\n"
        val joined = "#define F(x)  vec4(x)\n\n"
        assertEquals("/*\n#version 450\n*/\n#version 330\n$joined", GlslLines.joinContinuations("/*\n#version 450\n*/\n#version 330\n$body"))
        assertEquals("/*\n#version 330\n*/\n// a\n #version 450\n$body", GlslLines.joinContinuations("/*\n#version 330\n*/\n// a\n #version 450\n$body"))
    }

    @Test
    fun `leaves comments on their own lines`() {
        assertEquals("// art \\\nfloat q;\n", GlslLines.joinContinuations("// art \\\nfloat q;\n"))
        assertEquals("/* a \n b */ c\n", GlslLines.joinContinuations("/* a \\\n b */ c\n"))
    }
}
