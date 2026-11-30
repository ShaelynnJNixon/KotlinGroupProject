package com.example.app

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue



// "e2" -> Pair(4, 6). Column 0 is file a; row 0 is rank 8.
private fun sq(name: String): Pair<Int, Int> = Pair(name[0] - 'a', 8 - (name[1] - '0'))

// Plays moves written like "e2e4" and fails the test if any is rejected.
private fun GameState.play(vararg moves: String) {
    for (move in moves) {
        assertTrue(
            makeMove(sq(move.substring(0, 2)), sq(move.substring(2, 4))),
            "Move $move should have been legal"
        )
    }
}

private fun GameState.tryMove(move: String, promotion: PieceType = PieceType.QUEEN): Boolean =
    makeMove(sq(move.substring(0, 2)), sq(move.substring(2, 4)), promotion)

private fun GameState.pieceAt(square: String): Piece? = board.pieceAtPosition(sq(square))

// Everything about the game that a rejected move must not change.
private fun GameState.fingerprint(): List<Any?> {
    val squares = (0..7).flatMap { y ->
        (0..7).map { x -> board.pieceAtPosition(Pair(x, y))?.let { "${it.color} ${it.type}" } }
    }
    return listOf(currentTurn, status, history, halfmoveClock, fullmoveNumber, enPassantTarget) + squares
}

// Adds one piece to a board that was not set up with initBoard().
private fun Board.put(type: PieceType, color: PieceColor, square: String) {
    val position = sq(square)
    val piece: Piece = when (type) {
        PieceType.KING -> King(this, color, position)
        PieceType.QUEEN -> Queen(this, color, position)
        PieceType.ROOK -> Rook(this, color, position)
        PieceType.PAWN -> Pawn(this, color, position)
        else -> error("Add $type to put() if a test needs it")
    }
    placePiece(piece, position)
}

private val WHITE = PieceColor.WHITE
private val BLACK = PieceColor.BLACK

class GameStateTest {

    // starting state checks
    @Test
    fun newGameStartsWithWhiteToMoveOnStandardBoard() {
        val game = GameState()

        assertEquals(WHITE, game.currentTurn)
        assertEquals(GameStatus.IN_PROGRESS, game.status)
        assertFalse(game.isGameOver)
        assertTrue(game.history.isEmpty())
        assertEquals(0, game.halfmoveClock)
        assertEquals(1, game.fullmoveNumber)
        assertNull(game.enPassantTarget)

        assertEquals(PieceType.KING, game.pieceAt("e1")?.type)
        assertEquals(PieceType.QUEEN, game.pieceAt("d8")?.type)
        assertEquals(BLACK, game.pieceAt("a8")?.color)
        assertEquals(32, game.fingerprint().drop(6).count { it != null })
    }

    // turn change checks

    @Test
    fun legalMoveUpdatesBoardAndSwitchesTurn() {
        val game = GameState()

        assertTrue(game.tryMove("e2e4"))

        assertNull(game.pieceAt("e2"))
        assertEquals(PieceType.PAWN, game.pieceAt("e4")?.type)
        assertEquals(WHITE, game.pieceAt("e4")?.color)
        assertEquals(BLACK, game.currentTurn)
        assertEquals(listOf("e4"), game.history)
    }

    @Test
    fun fullmoveNumberGoesUpAfterBlackMoves() {
        val game = GameState()
        assertEquals(1, game.fullmoveNumber)

        game.play("e2e4")
        assertEquals(1, game.fullmoveNumber)

        game.play("e7e5")
        assertEquals(2, game.fullmoveNumber)
    }

    // cannot make invalid moves (does not change turn)

    @Test
    fun illegalPieceMoveIsRejectedAndChangesNothing() {
        val game = GameState()
        val before = game.fingerprint()

        assertFalse(game.tryMove("e2e5")) // pawn can't jump three squares
        assertFalse(game.tryMove("a1a3"))// rook is blocked by its own pawn

        assertEquals(before, game.fingerprint())
    }

    @Test
    fun movingTheOtherPlayersPieceIsRejected() {
        val game = GameState()
        val before = game.fingerprint()

        assertFalse(game.tryMove("e7e5")) // Black piece on White's turn

        assertEquals(before, game.fingerprint())
    }

    @Test
    fun squaresOffTheBoardAreRejected() {
        val game = GameState()
        val before = game.fingerprint()

        assertFalse(game.makeMove(Pair(-1, 0), Pair(0, 0)))
        assertFalse(game.makeMove(sq("a8"), Pair(8, 8)))

        assertEquals(before, game.fingerprint())
    }

    @Test
    fun pinnedPieceCannotMoveAwayFromTheLineOfAttack() {
        val board = Board()
        board.put(PieceType.KING, WHITE, "e1")
        board.put(PieceType.ROOK, WHITE, "e2")
        board.put(PieceType.ROOK, BLACK, "e8")
        board.put(PieceType.KING, BLACK, "h8")
        val game = GameState(board)
        val rook = game.pieceAt("e2")!!

        val moves = game.legalMoves(rook)
        assertFalse(sq("d2") in moves) // would expose the king
        assertTrue(sq("e5") in moves)
        assertTrue(sq("e8") in moves) // captures the attacker

        val before = game.fingerprint()
        assertFalse(game.tryMove("e2d2"))
        assertEquals(before, game.fingerprint())
    }

    @Test
    fun moveThatLeavesOwnKingInCheckIsRejected() {
        val board = Board()
        board.put(PieceType.KING, WHITE, "e1")
        board.put(PieceType.PAWN, WHITE, "a2")
        board.put(PieceType.ROOK, BLACK, "e8")
        board.put(PieceType.KING, BLACK, "h8")
        val game = GameState(board)
        val before = game.fingerprint()

        assertFalse(game.tryMove("a2a3")) // ignores the check on e1
        assertEquals(before, game.fingerprint())

        assertTrue(game.tryMove("e1d1"))// steps out of the check
        assertEquals(BLACK, game.currentTurn)
    }

    // general check

    @Test
    fun checkIsReportedAndMustBeAnswered() {
        val game = GameState()

        game.play("e2e4", "f7f6", "d1h5")

        assertEquals(GameStatus.CHECK, game.status)
        assertTrue(game.isInCheck(BLACK))
        assertEquals("Qh5+", game.history.last())

        val before = game.fingerprint()
        assertFalse(game.tryMove("a7a6"))// does not deal with the check
        assertEquals(before, game.fingerprint())

        game.play("g7g6") // blocks the diagonal
        assertEquals(GameStatus.IN_PROGRESS, game.status)
        assertFalse(game.isInCheck(BLACK))
    }

    // game over (womp womp)

    @Test
    fun foolsMateIsCheckmateAndEndsTheGame() {
        val game = GameState()

        game.play("f2f3", "e7e5", "g2g4", "d8h4")

        assertEquals(GameStatus.CHECKMATE, game.status)
        assertTrue(game.isGameOver)
        assertEquals("Qh4#", game.history.last())
        assertEquals(WHITE, game.currentTurn)

        val before = game.fingerprint()
        assertFalse(game.tryMove("e2e4")) // no moves after the game is over
        assertEquals(before, game.fingerprint())
    }

    @Test
    fun stalemateEndsTheGameWithoutCheck() {
        val board = Board()
        board.put(PieceType.KING, WHITE, "f7")
        board.put(PieceType.QUEEN, WHITE, "g5")
        board.put(PieceType.KING, BLACK, "h8")
        val game = GameState(board)

        game.play("g5g6")

        assertEquals(GameStatus.STALEMATE, game.status)
        assertTrue(game.isGameOver)
        assertFalse(game.isInCheck(BLACK))
        assertEquals("Qg6", game.history.last())

        val before = game.fingerprint()
        assertFalse(game.tryMove("h8g8"))
        assertEquals(before, game.fingerprint())
    }

    // en passant!

    @Test
    fun enPassantTargetIsSetAfterATwoSquarePawnMoveAndClearedAfterTheNextMove() {
        val game = GameState()

        game.play("e2e4")
        assertEquals(sq("e3"), game.enPassantTarget)
        assertEquals(sq("e3"), game.board.enPassantTarget)

        game.play("a7a6")
        assertNull(game.enPassantTarget)
    }

    @Test
    fun enPassantCaptureRemovesTheSkippedPawn() {
        val game = GameState()

        game.play("e2e4", "a7a6", "e4e5", "d7d5")
        assertEquals(sq("d6"), game.enPassantTarget)

        game.play("e5d6")

        assertEquals(PieceType.PAWN, game.pieceAt("d6")?.type)
        assertEquals(WHITE, game.pieceAt("d6")?.color)
        assertNull(game.pieceAt("d5"))// the captured pawn is gone
        assertNull(game.pieceAt("e5"))
        assertEquals("exd6", game.history.last())
    }

    @Test
    fun enPassantMustBeUsedImmediatelyOrIsLost() {
        val game = GameState()

        game.play("e2e4", "a7a6", "e4e5", "d7d5", "a2a3", "h7h6")

        val before = game.fingerprint()
        assertFalse(game.tryMove("e5d6"))
        assertEquals(before, game.fingerprint())
    }

    // castling check

    @Test
    fun kingsideCastlingMovesTheKingAndRook() {
        val game = GameState()

        game.play("e2e4", "e7e5", "g1f3", "b8c6", "f1c4", "g8f6", "e1g1")

        assertEquals(PieceType.KING, game.pieceAt("g1")?.type)
        assertEquals(PieceType.ROOK, game.pieceAt("f1")?.type)
        assertNull(game.pieceAt("e1"))
        assertNull(game.pieceAt("h1"))
        assertEquals("O-O", game.history.last())
    }

    @Test
    fun kingLosesCastlingRightsAfterMoving() {
        val board = Board()
        board.put(PieceType.KING, WHITE, "e1")
        board.put(PieceType.ROOK, WHITE, "h1")
        board.put(PieceType.KING, BLACK, "e8")
        val game = GameState(board)
        val king = game.pieceAt("e1")!!

        assertTrue(sq("g1") in game.legalMoves(king))// castling is available

        game.play("e1e2", "e8e7", "e2e1", "e7e8")// king walks away and back

        val before = game.fingerprint()
        assertFalse(game.tryMove("e1g1")) 
        assertEquals(before, game.fingerprint())
    }
        @Test
    fun queensideCastlingMovesTheKingAndRook() {
        val game = GameState()

        game.play("d2d4", "d7d5", "b1c3", "b8c6", "c1f4", "c8f5", "d1d2", "d8d7", "e1c1")

        assertEquals(PieceType.KING, game.pieceAt("c1")?.type)
        assertEquals(PieceType.ROOK, game.pieceAt("d1")?.type)
        assertNull(game.pieceAt("a1"))
        assertNull(game.pieceAt("e1"))
        assertEquals("O-O-O", game.history.last())
    }

    @Test
    fun blackCanCastleToo() {
        val game = GameState()

        game.play("e2e4", "e7e5", "g1f3", "g8f6", "f1c4", "f8c5", "d2d3", "e8g8")

        assertEquals(PieceType.KING, game.pieceAt("g8")?.type)
        assertEquals(BLACK, game.pieceAt("g8")?.color)
        assertEquals(PieceType.ROOK, game.pieceAt("f8")?.type)
        assertNull(game.pieceAt("h8"))
        assertEquals("O-O", game.history.last())
    }

    @Test
    fun cannotCastleWhileInCheck() {
        val board = Board()
        board.put(PieceType.KING, WHITE, "e1")
        board.put(PieceType.ROOK, WHITE, "h1")
        board.put(PieceType.ROOK, BLACK, "e8")
        board.put(PieceType.KING, BLACK, "a8")
        val game = GameState(board)
        val king = game.pieceAt("e1")!!

        assertFalse(sq("g1") in game.legalMoves(king))

        val before = game.fingerprint()
        assertFalse(game.tryMove("e1g1"))
        assertEquals(before, game.fingerprint())
    }

    @Test
    fun cannotCastleThroughAnAttackedSquare() {
        val board = Board()
        board.put(PieceType.KING, WHITE, "e1")
        board.put(PieceType.ROOK, WHITE, "h1")
        board.put(PieceType.ROOK, BLACK, "f8") // attacks f1, which the king would cross
        board.put(PieceType.KING, BLACK, "a8")
        val game = GameState(board)
        val king = game.pieceAt("e1")!!

        assertFalse(sq("g1") in game.legalMoves(king))
        assertTrue(sq("d1") in game.legalMoves(king))// ordinary king moves still work
    }

    // promotion checking

    private fun promotionGame(): GameState {
        val board = Board()
        board.put(PieceType.KING, WHITE, "e1")
        board.put(PieceType.KING, BLACK, "h5")
        board.put(PieceType.PAWN, WHITE, "a7")
        return GameState(board)
    }

    @Test
    fun pawnPromotesToQueenByDefault() {
        val game = promotionGame()

        assertTrue(game.tryMove("a7a8"))

        assertEquals(PieceType.QUEEN, game.pieceAt("a8")?.type)
        assertEquals(WHITE, game.pieceAt("a8")?.color)
        assertEquals("a8=Q", game.history.last())
    }

    @Test
    fun pawnCanPromoteToAKnight() {
        val game = promotionGame()

        assertTrue(game.tryMove("a7a8", PieceType.KNIGHT))

        assertEquals(PieceType.KNIGHT, game.pieceAt("a8")?.type)
        assertEquals("a8=N", game.history.last())
    }

    @Test
    fun promotingToAKingOrPawnIsRejected() {
        val game = promotionGame()
        val before = game.fingerprint()

        assertFalse(game.tryMove("a7a8", PieceType.KING))
        assertFalse(game.tryMove("a7a8", PieceType.PAWN))

        assertEquals(before, game.fingerprint())
        assertNotNull(game.pieceAt("a7"))
    }

        @Test
    fun blackPawnPromotesOnTheFirstRank() {
        val board = Board()
        board.put(PieceType.KING, WHITE, "h4")
        board.put(PieceType.KING, BLACK, "e8")
        board.put(PieceType.PAWN, BLACK, "a2")
        val game = GameState(board)

        game.play("h4g4", "a2a1")

        assertEquals(PieceType.QUEEN, game.pieceAt("a1")?.type)
        assertEquals(BLACK, game.pieceAt("a1")?.color)
        assertEquals("a1=Q", game.history.last())
    }

    @Test
    fun pawnCanPromoteByCapturing() {
        val board = Board()
        board.put(PieceType.KING, WHITE, "e1")
        board.put(PieceType.PAWN, WHITE, "b7")
        board.put(PieceType.ROOK, BLACK, "a8")
        board.put(PieceType.KING, BLACK, "h5")
        val game = GameState(board)

        assertTrue(game.tryMove("b7a8", PieceType.KNIGHT))

        assertEquals(PieceType.KNIGHT, game.pieceAt("a8")?.type)
        assertEquals(WHITE, game.pieceAt("a8")?.color)
        assertNull(game.pieceAt("b7"))
        assertEquals("bxa8=N", game.history.last())
    }

    // half move clock

    @Test
    fun halfmoveClockResetsOnPawnMovesAndCaptures() {
        val game = GameState()

        game.play("g1f3", "g8f6")
        assertEquals(2, game.halfmoveClock)

        game.play("e2e4") // pawn move
        assertEquals(0, game.halfmoveClock)

        game.play("f6e4") // capture
        assertEquals(0, game.halfmoveClock)

        game.play("f1e2") // quiet piece move
        assertEquals(1, game.halfmoveClock)
    }

    //king safety

    @Test
    fun kingCannotMoveIntoCheck() {
        val board = Board()
        board.put(PieceType.KING, WHITE, "e1")
        board.put(PieceType.ROOK, BLACK, "d8")
        board.put(PieceType.KING, BLACK, "h8")
        val game = GameState(board)
        val before = game.fingerprint()

        assertFalse(game.tryMove("e1d1"))
        assertEquals(before, game.fingerprint())

        assertTrue(game.tryMove("e1e2"))
    }

    @Test
    fun enPassantThatWouldExposeTheKingIsRejected() {
        val board = Board()
        board.put(PieceType.KING, WHITE, "a5")
        board.put(PieceType.PAWN, WHITE, "e5")
        board.put(PieceType.PAWN, WHITE, "a2")
        board.put(PieceType.PAWN, BLACK, "d7")
        board.put(PieceType.ROOK, BLACK, "h5")// would see the king once both pawns leave the rank
        board.put(PieceType.KING, BLACK, "h8")
        val game = GameState(board)

        game.play("a2a3", "d7d5")
        assertEquals(sq("d6"), game.enPassantTarget)

        val before = game.fingerprint()
        assertFalse(game.tryMove("e5d6"))
        assertEquals(before, game.fingerprint())
    }

    @Test
    fun rejectedMoveDoesNotClearTheEnPassantTarget() {
        val game = GameState()
        game.play("e2e4")

        assertFalse(game.tryMove("a7a2"))

        assertEquals(sq("e3"), game.enPassantTarget)
    }

    // checking notation and history

    @Test
    fun capturesAreWrittenWithAnX() {
        val pawnGame = GameState()
        pawnGame.play("e2e4", "d7d5", "e4d5")
        assertEquals("exd5", pawnGame.history.last())

        val knightGame = GameState()
        knightGame.play("e2e4", "e7e5", "g1f3", "b8c6", "f3e5")
        assertEquals("Nxe5", knightGame.history.last())
    }

    @Test
    fun scholarsMateIsCheckmateWithCaptureNotation() {
        val game = GameState()

        game.play("e2e4", "e7e5", "d1h5", "b8c6", "f1c4", "g8f6", "h5f7")

        assertEquals(GameStatus.CHECKMATE, game.status)
        assertTrue(game.isGameOver)
        assertEquals("Qxf7#", game.history.last())
    }

    @Test
    fun historyIsACopyThatOutsideCodeCannotChange() {
        val game = GameState()
        game.play("e2e4")

        val copy = game.history.toMutableList()
        copy.add("zzz")

        assertEquals(listOf("e4"), game.history)
    }
}