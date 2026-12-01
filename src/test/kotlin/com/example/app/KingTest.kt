package com.example.app

import com.example.app.PieceColor.BLACK
import com.example.app.PieceColor.WHITE
import kotlin.test.*

class KingTest {

    private fun Board.addKing(color: PieceColor, square: String): King =
        add(PieceType.KING, color, square) as King

    private fun Board.addRook(color: PieceColor, square: String): Rook =
        add(PieceType.ROOK, color, square) as Rook



    @Test
    fun kingCannotMoveOntoItsOwnPiece() {
        val board = Board()
        val king = board.addKing(WHITE, "e4")
        board.add(PieceType.PAWN, WHITE, "d4")

        assertEquals(listOf("d3", "d5", "e3", "e5", "f3", "f4", "f5"), names(king.canMoveTo()))
    }

    @Test
    fun kingCannotMoveIntoAttackedSquares() {
        val board = Board()
        val king = board.addKing(WHITE, "e1")
        board.add(PieceType.ROOK, BLACK, "d8")

        assertEquals(listOf("e2", "f1", "f2"), names(king.canMoveTo()))
    }

    @Test
    fun kingCanCaptureAnUnprotectedPieceButNotStepOntoSquaresItAttacks() {
        val board = Board()
        val king = board.addKing(WHITE, "e4")
        board.add(PieceType.KNIGHT, BLACK, "e5")

        assertEquals(listOf("d4", "d5", "e3", "e5", "f4", "f5"), names(king.canMoveTo()))
    }





}