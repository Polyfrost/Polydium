package org.polyfrost.polydium.client.perf

//? if >= 1.21.1 {
import com.ibm.icu.lang.UCharacter
import com.ibm.icu.lang.UCharacterDirection

object LtrText {
    private const val FIRST_RTL_CODE_POINT = 0x0590

    private const val REORDERING_CLASSES = (((((((((((1 shl UCharacterDirection.RIGHT_TO_LEFT) or
        (1 shl UCharacterDirection.RIGHT_TO_LEFT_ARABIC)) or
        (1 shl UCharacterDirection.ARABIC_NUMBER)) or
        (1 shl UCharacterDirection.LEFT_TO_RIGHT_EMBEDDING)) or
        (1 shl UCharacterDirection.LEFT_TO_RIGHT_OVERRIDE)) or
        (1 shl UCharacterDirection.RIGHT_TO_LEFT_EMBEDDING)) or
        (1 shl UCharacterDirection.RIGHT_TO_LEFT_OVERRIDE)) or
        (1 shl UCharacterDirection.POP_DIRECTIONAL_FORMAT)) or
        (1 shl UCharacterDirection.LEFT_TO_RIGHT_ISOLATE.toInt())) or
        (1 shl UCharacterDirection.RIGHT_TO_LEFT_ISOLATE.toInt())) or
        (1 shl UCharacterDirection.FIRST_STRONG_ISOLATE.toInt())) or
        (1 shl UCharacterDirection.POP_DIRECTIONAL_ISOLATE.toInt())

    @JvmStatic fun isSingleLtrRun(text: String): Boolean {
        var i = 0
        val length = text.length
        while (i < length) {
            val codePoint = text.codePointAt(i)
            i += Character.charCount(codePoint)
            if (codePoint >= FIRST_RTL_CODE_POINT && (REORDERING_CLASSES and (1 shl UCharacter.getDirection(codePoint))) != 0) {
                return false
            }
        }
        return true
    }
}
//?}
