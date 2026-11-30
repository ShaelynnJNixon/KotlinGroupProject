package com.example.app

import com.example.app.PieceColor.BLACK
import com.example.app.PieceColor.WHITE
import kotlin.test.*

class KnightTest {

    @Test
    fun knightJumpsOverSurroundingPieces() {
        val board = Board()
        val knight = board.add(PieceType.KNIGHT, WHITE, "d4")
        for (square in listOf("c3", "c4", "c5", "d3", "d5", "e3", "e4", "e5")) {
            board.add(PieceType.PAWN, WHITE, square)
        }

        assertEquals(8, knight.canMoveTo().size)
    }

    @Test
    fun knightCannotLandOnItsOwnPiece() {
        val board = Board()
        val knight = board.add(PieceType.KNIGHT, WHITE, "d4")
        board.add(PieceType.PAWN, WHITE, "e6")

        val moves = knight.canMoveTo()

        assertFalse(sqr("e6") in moves)
        assertEquals(7, moves.size)
    }

    @Test
    fun knightCanCaptureAnEnemyPiece() {
        val board = Board()
        val knight = board.add(PieceType.KNIGHT, WHITE, "d4")
        board.add(PieceType.PAWN, BLACK, "e6")

        assertTrue(sqr("e6") in knight.canMoveTo())
    }

    @Test
    fun knightThreatensOnlySquaresOnTheBoard() {
        val board = Board()
        val knight = board.add(PieceType.KNIGHT, WHITE, "h8")

        assertEquals(listOf("f7", "g6"), names(knight.threatens()))
    }

    @Test
    fun knightCannotMoveOneSquareStraight() {
        val board = Board()
        val knight = board.add(PieceType.KNIGHT, WHITE, "g1")

        assertFailsWith<IllegalArgumentException> { knight.moveTo(sqr("g2")) }
        assertSame(knight, board.pieceAtPosition(sqr("g1")))
    }
}