package com.example.app

import com.example.app.PieceColor.BLACK
import com.example.app.PieceColor.WHITE
import kotlin.test.*

// One entry per square using "WHITE PAWN" or "-" for an empty square.
private fun Board.layout(): List<String> = (0..7).flatMap { y ->
    (0..7).map { x -> pieceAtPosition(Pair(x, y))?.let { "${it.color} ${it.type}" } ?: "-" }
}

class BoardTest {

    private fun startingBoard() = Board().apply { initBoard() }

    //board settup

    @Test
    fun newBoardIsEmpty() {
        val board = Board()

        for (x in 0..7) {
            for (y in 0..7) {
                assertNull(board.pieceAtPosition(Pair(x, y)))
            }
        }
        assertNull(board.enPassantTarget)
    }

    @Test
    fun initBoardSetsUpTheStandardPosition() {
        val board = startingBoard()
        val backRank = listOf(
            PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP, PieceType.QUEEN,
            PieceType.KING, PieceType.BISHOP, PieceType.KNIGHT, PieceType.ROOK,
        )

        for (x in 0..7) {
            assertEquals(backRank[x], board.pieceAtPosition(Pair(x, 7))?.type)
            assertEquals(WHITE, board.pieceAtPosition(Pair(x, 7))?.color)
            assertEquals(PieceType.PAWN, board.pieceAtPosition(Pair(x, 6))?.type)
            assertEquals(WHITE, board.pieceAtPosition(Pair(x, 6))?.color)

            assertEquals(backRank[x], board.pieceAtPosition(Pair(x, 0))?.type)
            assertEquals(BLACK, board.pieceAtPosition(Pair(x, 0))?.color)
            assertEquals(PieceType.PAWN, board.pieceAtPosition(Pair(x, 1))?.type)
            assertEquals(BLACK, board.pieceAtPosition(Pair(x, 1))?.color)

            for (y in 2..5) {
                assertNull(board.pieceAtPosition(Pair(x, y)))
            }
        }
    }

    @Test
    fun pieceAtPositionRejectsSquaresOffTheBoard() {
        val board = Board()

        assertFailsWith<IllegalArgumentException> { board.pieceAtPosition(Pair(8, 0)) }
        assertFailsWith<IllegalArgumentException> { board.pieceAtPosition(Pair(-1, 0)) }
        assertFailsWith<IllegalArgumentException> { board.pieceAtPosition(Pair(0, 8)) }
        assertFailsWith<IllegalArgumentException> { board.pieceAtPosition(Pair(0, -1)) }
    }

    @Test
    fun spotIsFreeAndSpotIsOccupiedAgree() {
        val board = Board()
        board.add(PieceType.ROOK, WHITE, "a1")

        assertTrue(board.spotIsOccupied(sqr("a1")))
        assertFalse(board.spotIsFree(sqr("a1")))
        assertTrue(board.spotIsFree(sqr("b1")))
        assertFalse(board.spotIsOccupied(sqr("b1")))
    }

    @Test
    fun movePieceMovesThePieceAndUpdatesItsPosition() {
        val board = Board()
        val rook = board.add(PieceType.ROOK, WHITE, "a1")

        board.movePiece(rook, sqr("a4"))

        assertNull(board.pieceAtPosition(sqr("a1")))
        assertSame(rook, board.pieceAtPosition(sqr("a4")))
        assertEquals(sqr("a4"), rook.position)
    }

    @Test
    fun movePieceCanCaptureAnEnemyPiece() {
        val board = Board()
        val rook = board.add(PieceType.ROOK, WHITE, "a1")
        board.add(PieceType.PAWN, BLACK, "a5")

        board.movePiece(rook, sqr("a5"))

        assertSame(rook, board.pieceAtPosition(sqr("a5")))
        assertNull(board.pieceAtPosition(sqr("a1")))
    }

    @Test
    fun movePieceRejectsCapturingAFriendlyPiece() {
        val board = Board()
        val rook = board.add(PieceType.ROOK, WHITE, "a1")
        board.add(PieceType.PAWN, WHITE, "a3")

        assertFailsWith<IllegalArgumentException> { board.movePiece(rook, sqr("a3")) }

        assertSame(rook, board.pieceAtPosition(sqr("a1")))
        assertEquals(sqr("a1"), rook.position)
    }

    @Test
    fun movePieceRejectsADestinationOffTheBoard() {
        val board = Board()
        val rook = board.add(PieceType.ROOK, WHITE, "a1")

        assertFailsWith<IllegalArgumentException> { board.movePiece(rook, Pair(8, 7)) }

        assertSame(rook, board.pieceAtPosition(sqr("a1")))
    }

     @Test
    fun captureByPositionRemovesThePiece() {
        val board = Board()
        board.add(PieceType.ROOK, WHITE, "a1")

        board.capture(sqr("a1"))

        assertNull(board.pieceAtPosition(sqr("a1")))
    }

    @Test
    fun promoteCanMakeAQueenRookBishopOrKnight() {
        for (type in listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)) {
            val board = Board()
            val pawn = board.add(PieceType.PAWN, BLACK, "c1")

            board.promote(pawn, type)

            assertEquals(type, board.pieceAtPosition(sqr("c1"))?.type, "promoting to $type")
            assertEquals(BLACK, board.pieceAtPosition(sqr("c1"))?.color)
        }
    }

    @Test
    fun promoteRejectsPiecesThatAreNotPawns() {
        val board = Board()
        val rook = board.add(PieceType.ROOK, WHITE, "a8")

        assertFailsWith<IllegalArgumentException> { board.promote(rook) }
    }

    @Test
    fun promoteRejectsAPawnThatHasNotReachedTheLastRow() {
        val board = Board()
        val pawn = board.add(PieceType.PAWN, WHITE, "a5")

        assertFailsWith<IllegalArgumentException> { board.promote(pawn) }
    }


}