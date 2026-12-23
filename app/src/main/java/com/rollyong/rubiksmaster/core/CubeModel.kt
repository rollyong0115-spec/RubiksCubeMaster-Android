package com.rollyong.rubiksmaster.core

import androidx.compose.ui.graphics.Color

enum class CubeFace(val code: Char, val title: String, val center: StickerColor) {
    U('U', "Up", StickerColor.WHITE),
    R('R', "Right", StickerColor.RED),
    F('F', "Front", StickerColor.GREEN),
    D('D', "Down", StickerColor.YELLOW),
    L('L', "Left", StickerColor.ORANGE),
    B('B', "Back", StickerColor.BLUE)
}

enum class StickerColor(val facelet: Char, val argb: Long, val label: String) {
    WHITE('U', 0xFFF2F1EA, "White"),
    RED('R', 0xFFE44D4D, "Red"),
    GREEN('F', 0xFF31B77A, "Green"),
    YELLOW('D', 0xFFF4D13D, "Yellow"),
    ORANGE('L', 0xFFFF963F, "Orange"),
    BLUE('B', 0xFF438BEA, "Blue");

    fun asComposeColor(): Color = Color(argb)

    companion object {
        fun fromRgb(red: Int, green: Int, blue: Int): StickerColor {
            val hsv = FloatArray(3)
            android.graphics.Color.RGBToHSV(red, green, blue, hsv)
            val hue = hsv[0]
            val saturation = hsv[1]
            val value = hsv[2]
            if (saturation < 0.23f && value > 0.58f) return WHITE
            return when {
                hue < 14f || hue >= 345f -> RED
                hue < 42f -> ORANGE
                hue < 72f -> YELLOW
                hue < 165f -> GREEN
                hue < 275f -> BLUE
                else -> RED
            }
        }
    }
}

data class CubeState private constructor(val faces: Map<CubeFace, List<StickerColor>>) {
    fun sticker(face: CubeFace, index: Int): StickerColor = faces.getValue(face)[index]

    fun withSticker(face: CubeFace, index: Int, color: StickerColor): CubeState {
        require(index in 0..8)
        if (index == 4) return this
        val updated = faces.toMutableMap()
        updated[face] = faces.getValue(face).toMutableList().also { it[index] = color }
        return CubeState(updated)
    }

    fun withScannedFace(face: CubeFace, colors: List<StickerColor>): CubeState {
        require(colors.size == 9)
        val fixed = colors.toMutableList().also { it[4] = face.center }
        return CubeState(faces.toMutableMap().also { it[face] = fixed })
    }

    fun count(color: StickerColor): Int = faces.values.sumOf { list -> list.count { it == color } }

    fun validationErrors(): List<String> {
        val errors = mutableListOf<String>()
        if (faces.keys != CubeFace.entries.toSet()) errors += "All six faces must be entered."
        StickerColor.entries.forEach { color ->
            val actual = count(color)
            if (actual != 9) errors += "${color.label}: found $actual stickers; exactly 9 are required."
        }
        CubeFace.entries.forEach { face ->
            if (sticker(face, 4) != face.center) errors += "The ${face.title} face centre cannot be changed."
        }
        return errors
    }

    /** Kociemba facelet order: U, R, F, D, L, B; 9 stickers per face. */
    fun toFaceletString(): String = CubeFace.entries.joinToString(separator = "") { face ->
        faces.getValue(face).joinToString(separator = "") { it.facelet.toString() }
    }

    companion object {
        fun solved(): CubeState = CubeState(
            CubeFace.entries.associateWith { face -> List(9) { face.center } }
        )
    }
}

data class MoveStep(
    val index: Int,
    val notation: String,
    val title: String,
    val instruction: String,
    val detail: String
)

fun makeMoveSteps(moves: List<String>): List<MoveStep> = moves.mapIndexed { index, notation ->
    val faceLetter = notation.firstOrNull() ?: '?'
    val faceName = when (faceLetter) {
        'U' -> "upper"
        'R' -> "right"
        'F' -> "front"
        'D' -> "bottom"
        'L' -> "left"
        'B' -> "back"
        else -> "selected"
    }
    val turn = when {
        notation.endsWith("2") -> "180° half-turn"
        notation.endsWith("'") -> "90° counter-clockwise turn"
        else -> "90° clockwise turn"
    }
    val direction = when {
        notation.endsWith("2") -> "Turn the $faceName face halfway around (180°)."
        notation.endsWith("'") -> "Turn the $faceName face counter-clockwise by 90°."
        else -> "Turn the $faceName face clockwise by 90°."
    }
    MoveStep(
        index = index,
        notation = notation,
        title = "Move ${index + 1}: $notation",
        instruction = direction,
        detail = "$turn. Look directly at the face being turned to judge clockwise direction. Keep the whole cube in the same orientation; do not rotate the entire cube."
    )
}
