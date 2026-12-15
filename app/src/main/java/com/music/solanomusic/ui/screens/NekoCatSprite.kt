// SPDX-License-Identifier: Apache-2.0
// Cat vector parts are adapted from Android Open Source Project's Android Neko
// Easter egg, distributed under Apache License 2.0. See assets/licenses.
package com.music.solanomusic.ui.screens

import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import com.music.solanomusic.R

/** Renders the original Neko vector sprite pieces as one compact cat. */
@Composable
internal fun NekoCatSprite(name: String, modifier: Modifier = Modifier, variant: Int = name.hashCode()) {
    val context = LocalContext.current
    val colors = remember {
        intArrayOf(
            0xFFFF8F00.toInt(), // orange
            0xFF795548.toInt(), // brown
            0xFF616161.toInt(), // gray
            0xFFFFF9C4.toInt(), // buff
            0xFF212121.toInt(), // black
        )
    }
    val coat = colors[Math.floorMod(variant, colors.size)]
    val trim = when (Math.floorMod(variant / colors.size, 4)) {
        0 -> 0xFFF44336.toInt()
        1 -> 0xFF2196F3.toInt()
        2 -> 0xFF4CAF50.toInt()
        else -> 0xFFFFC107.toInt()
    }
    val parts = remember(context, coat, trim) {
        fun part(@DrawableRes id: Int, tint: Int): Drawable =
            requireNotNull(context.getDrawable(id)).mutate().apply { setTint(tint) }

        val pink = if (coat == 0xFF212121.toInt()) 0xFFEF9A9A.toInt() else 0xFFFFB6B6.toInt()
        val dark = if (coat == 0xFF212121.toInt()) 0xFFFFFFFF.toInt() else 0xFF212121.toInt()
        listOf(
            part(R.drawable.neko_collar, trim),
            part(R.drawable.neko_left_ear, coat),
            part(R.drawable.neko_left_ear_inside, pink),
            part(R.drawable.neko_right_ear, coat),
            part(R.drawable.neko_right_ear_inside, pink),
            part(R.drawable.neko_head, coat),
            part(R.drawable.neko_face_spot, 0xFFFFFFFF.toInt()),
            part(R.drawable.neko_cap, trim),
            part(R.drawable.neko_left_eye, dark),
            part(R.drawable.neko_right_eye, dark),
            part(R.drawable.neko_nose, dark),
            part(R.drawable.neko_mouth, dark),
            part(R.drawable.neko_tail, coat),
            part(R.drawable.neko_tail_cap, 0xFFFFFFFF.toInt()),
            part(R.drawable.neko_tail_shadow, 0x33000000),
            part(R.drawable.neko_foot1, coat),
            part(R.drawable.neko_leg1, coat),
            part(R.drawable.neko_foot2, coat),
            part(R.drawable.neko_leg2, coat),
            part(R.drawable.neko_foot3, coat),
            part(R.drawable.neko_leg3, coat),
            part(R.drawable.neko_foot4, coat),
            part(R.drawable.neko_leg4, coat),
            part(R.drawable.neko_leg2_shadow, 0x33000000),
            part(R.drawable.neko_body, coat),
            part(R.drawable.neko_belly, 0xFFFFFFFF.toInt()),
            part(R.drawable.neko_back, 0xFFFFFFFF.toInt()),
            part(R.drawable.neko_bowtie, trim),
        )
    }

    Canvas(modifier) {
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            native.save()
            native.scale(size.width / 48f, size.height / 48f)
            parts.forEach { drawable ->
                drawable.setBounds(0, 0, 48, 48)
                drawable.draw(native)
            }
            native.restore()
        }
    }
}
