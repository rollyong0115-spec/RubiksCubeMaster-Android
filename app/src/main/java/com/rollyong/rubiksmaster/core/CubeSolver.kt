package com.rollyong.rubiksmaster.core

import cs.min2phase.Search
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object CubeSolver {
    suspend fun solve(state: CubeState): List<String> = withContext(Dispatchers.Default) {
        val errors = state.validationErrors()
        require(errors.isEmpty()) { errors.joinToString("\n") }

        Search.init()
        val raw = Search().solution(
            state.toFaceletString(),
            21,
            100_000_000L,
            0,
            0
        ) ?: ""

        require(!raw.startsWith("Error", ignoreCase = true)) {
            "The entered colors do not describe a solvable 3×3 cube ($raw). Check the face order and sticker colors."
        }

        raw.trim()
            .split(Regex("\\s+"))
            .filter { token -> token.matches(Regex("[URFDLB](2|')?")) }
    }
}
