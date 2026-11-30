package com.example.app

import com.example.app.PieceColor.BLACK
import com.example.app.PieceColor.WHITE
import kotlin.test.*

class QueenTest {


    @Test
    fun ownPieceBlocksTheQueenAndEverythingBehindIt() {
        val board = Board()
        val queen = board.add(PieceType.QUEEN, WHITE, "d4")
        board.add(PieceType.PAWN, WHITE, "d6")

        val moves = queen.canMoveTo()

        assertTrue(sqr("d5") in moves)
        assertFalse(sqr("d6") in moves)
        assertFalse(sqr("d7") in moves)
        assertFalse(sqr("d8") in moves)
    }

    @Test
    fun queenCanCaptureAnEnemyPieceButNotJumpOverIt() {
        val board = Board()
        val queen = board.add(PieceType.QUEEN, WHITE, "d4")
        board.add(PieceType.PAWN, BLACK, "d6")

        val moves = queen.canMoveTo()

        assertTrue(sqr("d6") in moves)
        assertFalse(sqr("d7") in moves)
    }


    @Test
    fun queenCannotMoveLikeAKnight() {
        val board = Board()
        val queen = board.add(PieceType.QUEEN, WHITE, "d4")

        assertFailsWith<IllegalArgumentException> { queen.moveTo(sqr("e6")) }
        assertSame(queen, board.pieceAtPosition(sqr("d4")))
    }
}