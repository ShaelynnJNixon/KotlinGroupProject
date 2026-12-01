package com.example.app

import com.example.app.PieceColor.BLACK
import com.example.app.PieceColor.WHITE
import kotlin.test.*

class PawnTest {

    private fun Board.addPawn(color: PieceColor, square: String): Pawn =
        add(PieceType.PAWN, color, square) as Pawn

    @Test
    fun whitePawnOnItsStartingSquareCanMoveOneOrTwo() {
        val board = Board()
        val pawn = board.addPawn(WHITE, "e2")

        assertEquals(listOf("e3", "e4"), names(pawn.canMoveTo()))
    }

    @Test
    fun blackPawnOnItsStartingSquareCanMoveOneOrTwo() {
        val board = Board()
        val pawn = board.addPawn(BLACK, "e7")

        assertEquals(listOf("e5", "e6"), names(pawn.canMoveTo()))
    }

    @Test
    fun pawnAwayFromItsStartingSquareMovesOneSquare() {
        val board = Board()
        val pawn = board.addPawn(WHITE, "e3")

        assertEquals(listOf("e4"), names(pawn.canMoveTo()))
    }

    @Test
    fun pawnThatHasMovedCannotDoubleStepAgain() {
        val board = Board()
        val pawn = board.addPawn(WHITE, "e2")
        pawn.hasMoved = true

        assertEquals(listOf("e3"), names(pawn.canMoveTo()))
    }

    @Test
    fun pawnDoesNotCaptureItsOwnPieces() {
        val board = Board()
        val pawn = board.addPawn(WHITE, "e4")
        board.add(PieceType.KNIGHT, WHITE, "d5")
        board.add(PieceType.PAWN, BLACK, "f5")

        assertEquals(listOf("e5", "f5"), names(pawn.canMoveTo()))
    }

    @Test
    fun pawnCannotCaptureStraightAhead() {
        val board = Board()
        val pawn = board.addPawn(WHITE, "e4")
        board.add(PieceType.PAWN, BLACK, "e5")

        assertTrue(pawn.canMoveTo().isEmpty())
    }

    @Test
    fun pawnCaptureRemovesTheEnemyPiece() {
        val board = Board()
        val pawn = board.addPawn(WHITE, "e4")
        board.add(PieceType.PAWN, BLACK, "d5")

        pawn.moveTo(sqr("d5"))

        assertSame(pawn, board.pieceAtPosition(sqr("d5")))
        assertNull(board.pieceAtPosition(sqr("e4")))
    }

    @Test
    fun pawnCanPromoteByCapturing() {
        val board = Board()
        val pawn = board.addPawn(WHITE, "b7")
        board.add(PieceType.ROOK, BLACK, "a8")

        pawn.moveTo(sqr("a8"), PieceType.ROOK)

        val promoted = board.pieceAtPosition(sqr("a8"))
        assertEquals(PieceType.ROOK, promoted?.type)
        assertEquals(WHITE, promoted?.color)
        assertTrue((promoted as Rook).hasMoved)
    }
}