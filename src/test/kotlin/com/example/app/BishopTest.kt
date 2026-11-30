package com.example.app

import com.example.app.PieceColor.BLACK
import com.example.app.PieceColor.WHITE
import kotlin.test.*

class BishopTest {


    @Test
    fun bishopStaysOnItsOwnColourOfSquare() {
        val board = Board()
        val bishop = board.add(PieceType.BISHOP, WHITE, "d4")
        val (x, y) = bishop.position

        for ((moveX, moveY) in bishop.canMoveTo()) {
            assertEquals((x + y) % 2, (moveX + moveY) % 2, "($moveX, $moveY) is the wrong colour")
        }
    }

    @Test
    fun bishopCanCaptureAnEnemyPieceButNotJumpOverIt() {
        val board = Board()
        val bishop = board.add(PieceType.BISHOP, WHITE, "c1")
        board.add(PieceType.PAWN, BLACK, "d2")
        board.add(PieceType.PAWN, WHITE, "b2")

        assertEquals(listOf("d2"), names(bishop.canMoveTo()))
    }

    @Test
    fun bishopThreatensAnOwnPieceButNothingBehindIt() {
        val board = Board()
        val bishop = board.add(PieceType.BISHOP, WHITE, "c1")
        board.add(PieceType.PAWN, WHITE, "d2")

        assertEquals(listOf("a3", "b2", "d2"), names(bishop.threatens()))
    }

    @Test
    fun bishopMovesAndUpdatesTheBoard() {
        val board = Board()
        val bishop = board.add(PieceType.BISHOP, WHITE, "c1")

        bishop.moveTo(sqr("f4"))

        assertSame(bishop, board.pieceAtPosition(sqr("f4")))
        assertNull(board.pieceAtPosition(sqr("c1")))
        assertEquals(sqr("f4"), bishop.position)
    }

    @Test
    fun bishopCannotMoveInAStraightLine() {
        val board = Board()
        val bishop = board.add(PieceType.BISHOP, WHITE, "c1")

        assertFailsWith<IllegalArgumentException> { bishop.moveTo(sqr("c3")) }
        assertSame(bishop, board.pieceAtPosition(sqr("c1")))
    }
}