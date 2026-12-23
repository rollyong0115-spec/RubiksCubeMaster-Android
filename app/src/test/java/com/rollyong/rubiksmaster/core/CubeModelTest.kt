package com.rollyong.rubiksmaster.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CubeModelTest {
    @Test fun solvedCubeHasNineOfEachColorAndNoValidationErrors() {
        val cube = CubeState.solved()
        StickerColor.entries.forEach { assertEquals(9, cube.count(it)) }
        assertTrue(cube.validationErrors().isEmpty())
    }

    @Test fun solvedCubeUsesKociembaFaceletOrder() {
        val expected = "U".repeat(9) + "R".repeat(9) + "F".repeat(9) +
            "D".repeat(9) + "L".repeat(9) + "B".repeat(9)
        assertEquals(expected, CubeState.solved().toFaceletString())
    }

    @Test fun centerStickersCannotBeChanged() {
        val cube = CubeState.solved()
        assertEquals(cube, cube.withSticker(CubeFace.F, 4, StickerColor.RED))
    }

    @Test fun moveExplanationRecognizesPrimeAndHalfTurns() {
        val steps = makeMoveSteps(listOf("R", "U'", "F2"))
        assertEquals("Turn the right face clockwise by 90°.", steps[0].instruction)
        assertEquals("Turn the upper face counter-clockwise by 90°.", steps[1].instruction)
        assertEquals("Turn the front face halfway around (180°).", steps[2].instruction)
    }
}
