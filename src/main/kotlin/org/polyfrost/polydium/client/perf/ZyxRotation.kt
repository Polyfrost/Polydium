package org.polyfrost.polydium.client.perf

import org.joml.Math
import org.joml.Matrix3f
import org.joml.Matrix4f
import org.joml.Matrix4fc
import org.joml.Options

object ZyxRotation {
    private const val ROTATION_PROPERTIES = Matrix4fc.PROPERTY_AFFINE.toInt() or Matrix4fc.PROPERTY_ORTHONORMAL.toInt()
    private const val ROTATED_PROPERTIES = ((Matrix4fc.PROPERTY_PERSPECTIVE.toInt() or Matrix4fc.PROPERTY_IDENTITY.toInt()) or Matrix4fc.PROPERTY_TRANSLATION.toInt()).inv()

    @JvmStatic fun rotate(pose: Matrix4f, normal: Matrix3f, angleZ: Float, angleY: Float, angleX: Float) {
        val sinX = sin(angleX)
        val cosX = cos(sinX, angleX)
        val sinY = sin(angleY)
        val cosY = cos(sinY, angleY)
        val sinZ = sin(angleZ)
        val cosZ = cos(sinZ, angleZ)
        rotate(pose, sinX, cosX, sinY, cosY, sinZ, cosZ)
        rotate(normal, sinX, cosX, sinY, cosY, sinZ, cosZ)
    }

    @JvmStatic private fun sin(angle: Float): Float {
        if (angle == 0.0F && !Options.FASTMATH) {
            return angle
        }
        return Math.sin(angle)
    }

    @JvmStatic private fun cos(sin: Float, angle: Float): Float {
        if (angle == 0.0F && !Options.FASTMATH) {
            return 1.0F
        }
        return Math.cosFromSin(sin, angle)
    }

    @JvmStatic private fun rotate(m: Matrix4f, sinX: Float, cosX: Float, sinY: Float, cosY: Float, sinZ: Float, cosZ: Float) {
        val properties = m.properties()
        if ((properties and Matrix4fc.PROPERTY_IDENTITY.toInt()) != 0) {
            rotation(m, sinX, cosX, sinY, cosY, sinZ, cosZ)
            return
        }
        if ((properties and Matrix4fc.PROPERTY_TRANSLATION.toInt()) != 0) {
            val x = m.m30()
            val y = m.m31()
            val z = m.m32()
            rotation(m, sinX, cosX, sinY, cosY, sinZ, cosZ)
            m.setTranslation(x, y, z)
            return
        }
        val mSinZ = -sinZ
        val mSinY = -sinY
        val mSinX = -sinX
        val nm00 = m.m00() * cosZ + m.m10() * sinZ
        val nm01 = m.m01() * cosZ + m.m11() * sinZ
        val nm02 = m.m02() * cosZ + m.m12() * sinZ
        val nm10 = m.m00() * mSinZ + m.m10() * cosZ
        val nm11 = m.m01() * mSinZ + m.m11() * cosZ
        val nm12 = m.m02() * mSinZ + m.m12() * cosZ
        val nm20 = nm00 * sinY + m.m20() * cosY
        val nm21 = nm01 * sinY + m.m21() * cosY
        val nm22 = nm02 * sinY + m.m22() * cosY
        if ((properties and Matrix4fc.PROPERTY_AFFINE.toInt()) != 0) {
            m.set(
                nm00 * cosY + m.m20() * mSinY, nm01 * cosY + m.m21() * mSinY, nm02 * cosY + m.m22() * mSinY, 0.0F,
                nm10 * cosX + nm20 * sinX, nm11 * cosX + nm21 * sinX, nm12 * cosX + nm22 * sinX, 0.0F,
                nm10 * mSinX + nm20 * cosX, nm11 * mSinX + nm21 * cosX, nm12 * mSinX + nm22 * cosX, 0.0F,
                m.m30(), m.m31(), m.m32(), m.m33()
            )
        } else {
            val nm03 = m.m03() * cosZ + m.m13() * sinZ
            val nm13 = m.m03() * mSinZ + m.m13() * cosZ
            val nm23 = nm03 * sinY + m.m23() * cosY
            m.set(
                nm00 * cosY + m.m20() * mSinY, nm01 * cosY + m.m21() * mSinY, nm02 * cosY + m.m22() * mSinY, nm03 * cosY + m.m23() * mSinY,
                nm10 * cosX + nm20 * sinX, nm11 * cosX + nm21 * sinX, nm12 * cosX + nm22 * sinX, nm13 * cosX + nm23 * sinX,
                nm10 * mSinX + nm20 * cosX, nm11 * mSinX + nm21 * cosX, nm12 * mSinX + nm22 * cosX, nm13 * mSinX + nm23 * cosX,
                m.m30(), m.m31(), m.m32(), m.m33()
            )
        }
        m.assume(properties and ROTATED_PROPERTIES)
    }

    @JvmStatic private fun rotation(m: Matrix4f, sinX: Float, cosX: Float, sinY: Float, cosY: Float, sinZ: Float, cosZ: Float) {
        val nm20 = cosZ * sinY
        val nm21 = sinZ * sinY
        m.set(
            cosZ * cosY, sinZ * cosY, -sinY, 0.0F,
            -sinZ * cosX + nm20 * sinX, cosZ * cosX + nm21 * sinX, cosY * sinX, 0.0F,
            -sinZ * -sinX + nm20 * cosX, cosZ * -sinX + nm21 * cosX, cosY * cosX, 0.0F,
            0.0F, 0.0F, 0.0F, 1.0F
        )
        m.assume(ROTATION_PROPERTIES)
    }

    @JvmStatic private fun rotate(m: Matrix3f, sinX: Float, cosX: Float, sinY: Float, cosY: Float, sinZ: Float, cosZ: Float) {
        val mSinZ = -sinZ
        val mSinY = -sinY
        val mSinX = -sinX
        val nm00 = m.m00 * cosZ + m.m10 * sinZ
        val nm01 = m.m01 * cosZ + m.m11 * sinZ
        val nm02 = m.m02 * cosZ + m.m12 * sinZ
        val nm10 = m.m00 * mSinZ + m.m10 * cosZ
        val nm11 = m.m01 * mSinZ + m.m11 * cosZ
        val nm12 = m.m02 * mSinZ + m.m12 * cosZ
        val nm20 = nm00 * sinY + m.m20 * cosY
        val nm21 = nm01 * sinY + m.m21 * cosY
        val nm22 = nm02 * sinY + m.m22 * cosY
        m.m00 = nm00 * cosY + m.m20 * mSinY
        m.m01 = nm01 * cosY + m.m21 * mSinY
        m.m02 = nm02 * cosY + m.m22 * mSinY
        m.m10 = nm10 * cosX + nm20 * sinX
        m.m11 = nm11 * cosX + nm21 * sinX
        m.m12 = nm12 * cosX + nm22 * sinX
        m.m20 = nm10 * mSinX + nm20 * cosX
        m.m21 = nm11 * mSinX + nm21 * cosX
        m.m22 = nm12 * mSinX + nm22 * cosX
    }
}
