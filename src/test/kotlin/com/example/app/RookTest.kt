package com.example.app

import com.example.app.PieceColor.BLACK
import com.example.app.PieceColor.WHITE
import kotlin.test.*

class RookTest {

    private fun Board.addRook(color: PieceColor, square: String): Rook =
        add(PieceType.ROOK, color, square) as Rook


    @Test
    fun ownPieceBlocksTheRookAndEverythingBehindIt() {
        val board = Board()
        val rook = board.addRook(WHITE, "d4")
        board.add(PieceType.PAWN, WHITE, "d6")

        val moves = rook.canMoveTo()

        assertTrue(sqr("d5") in moves)
        assertFalse(sqr("d6") in moves)
        assertFalse(sqr("d7") in moves)
    }


    @Test
    fun rookBoxedInByItsOwnPiecesCannotMove() {
        val board = Board()
        val rook = board.addRook(WHITE, "a1")
        board.add(PieceType.PAWN, WHITE, "a2")
        board.add(PieceType.KNIGHT, WHITE, "b1")

        assertTrue(rook.canMoveTo().isEmpty())
        assertFalse(rook.canMove())
    }

    @Test
    fun rookThreatensAnOwnPieceButNothingBehindIt() {
        val board = Board()
        val rook = board.addRook(WHITE, "a1")
        board.add(PieceType.PAWN, WHITE, "a3")

        val threatened = rook.threatens()

        assertTrue(sqr("a2") in threatened)
        assertTrue(sqr("a3") in threatened)
        assertFalse(sqr("a4") in threatened)
    }

    @Test
    fun rookCannotMoveDiagonallyOrOntoItsOwnPiece() {
        val board = Board()
        val rook = board.addRook(WHITE, "a1")
        board.add(PieceType.PAWN, WHITE, "a3")

        assertFailsWith<IllegalArgumentException> { rook.moveTo(sqr("b2")) }
        assertFailsWith<IllegalArgumentException> { rook.moveTo(sqr("a3")) }

        assertSame(rook, board.pieceAtPosition(sqr("a1")))
        assertFalse(rook.hasMoved)
    }
}