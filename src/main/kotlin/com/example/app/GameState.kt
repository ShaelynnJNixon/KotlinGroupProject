package com.example.app

import kotlin.math.abs

enum class GameStatus { IN_PROGRESS, CHECK, CHECKMATE, STALEMATE }

fun PieceColor.opposite(): PieceColor =
    if (this == PieceColor.WHITE) PieceColor.BLACK else PieceColor.WHITE

/**
 * Holds the state of one chess game: the board, whose turn it is, the game
 * status, the move history, and the extra state needed for special moves.
 *
 * Castling rights are not stored here: they already live in King.hasMoved
 * and Rook.hasMoved.
 */
class GameState(val board: Board = Board().apply { initBoard() }) {

    // Only this class can change these
    var currentTurn: PieceColor = PieceColor.WHITE
        private set

    var status: GameStatus = GameStatus.IN_PROGRESS
        private set

    // Square a pawn just skipped over with a two-square move, or null.
    // Pawn does not use this yet; en passant capture still needs to be added there.
    var enPassantTarget: Pair<Int, Int>? = null
        private set

    // Moves since the last capture or pawn move (for the fifty-move rule)
    var halfmoveClock: Int = 0
        private set

    // Starts at 1 and goes up after each Black move
    var fullmoveNumber: Int = 1
        private set

    private val moveHistory = mutableListOf<String>()

    // A copy, so outside code can't change the real history
    val history: List<String>
        get() = moveHistory.toList()

    val isGameOver: Boolean
        get() = status == GameStatus.CHECKMATE || status == GameStatus.STALEMATE

    /**
     * Tries to play a move for the current player.
     * @return true if the move was played; false if it was rejected, in which
     * case nothing about the game has changed.
     */
    fun makeMove(from: Pair<Int, Int>, to: Pair<Int, Int>): Boolean {
        if (isGameOver) return false
        if (!onBoard(from) || !onBoard(to)) return false

        val piece = board.pieceAtPosition(from) ?: return false
        if (piece.color != currentTurn) return false
        if (to !in legalMoves(piece)) return false

        // Gather what we need before the move changes the board
        val captured = board.pieceAtPosition(to)
        val isPawn = piece.type == PieceType.PAWN
        val notation = notationFor(piece, from, to, captured)
        val mover = piece.color

        piece.moveTo(to)

        enPassantTarget =
            if (isPawn && abs(to.second - from.second) == 2) Pair(from.first, (from.second + to.second) / 2)
            else null
        halfmoveClock = if (isPawn || captured != null) 0 else halfmoveClock + 1
        if (mover == PieceColor.BLACK) fullmoveNumber++

        currentTurn = mover.opposite()
        updateStatus()

        val suffix = when (status) {
            GameStatus.CHECKMATE -> "#"
            GameStatus.CHECK -> "+"
            else -> ""
        }
        moveHistory.add(notation + suffix)
        return true
    }

    /** True if the given color's king is currently attacked. */
    fun isInCheck(color: PieceColor): Boolean {
        val king = findKing(color) ?: return false
        return board.spotIsThreatenedByColor(king, color.opposite())
    }

    /**
     * Moves the piece can really make: its own possible moves, minus any that
     * would leave its own king in check.
     */
    fun legalMoves(piece: Piece): List<Pair<Int, Int>> {
        val origin = piece.position
        return piece.canMoveTo().filter { dest ->
            val target = board.pieceAtPosition(dest)
            if (target?.type == PieceType.KING) return@filter false

            // Try the move, look at the result, then put everything back
            board.movePiece(piece, dest)
            val safe = !isInCheck(piece.color)
            board.movePiece(piece, origin)
            if (target != null) board.placePiece(target, dest)
            safe
        }
    }

    private fun hasLegalMove(color: PieceColor): Boolean =
        piecesOf(color).any { legalMoves(it).isNotEmpty() }

    private fun updateStatus() {
        val inCheck = isInCheck(currentTurn)
        val canMove = hasLegalMove(currentTurn)
        status = when {
            inCheck && !canMove -> GameStatus.CHECKMATE
            !inCheck && !canMove -> GameStatus.STALEMATE
            inCheck -> GameStatus.CHECK
            else -> GameStatus.IN_PROGRESS
        }
    }

    private fun onBoard(position: Pair<Int, Int>): Boolean =
        position.first in 0..7 && position.second in 0..7

    private fun findKing(color: PieceColor): Pair<Int, Int>? {
        for (x in 0..7) {
            for (y in 0..7) {
                val piece = board.pieceAtPosition(Pair(x, y))
                if (piece != null && piece.type == PieceType.KING && piece.color == color) {
                    return Pair(x, y)
                }
            }
        }
        return null
    }

    private fun piecesOf(color: PieceColor): List<Piece> =
        (0..7).flatMap { x ->
            (0..7).mapNotNull { y ->
                board.pieceAtPosition(Pair(x, y))?.takeIf { it.color == color }
            }
        }

    // Column 0 is file "a"; row 0 is rank 8 (Black's back rank)
    private fun squareName(position: Pair<Int, Int>): String =
        "${'a' + position.first}${8 - position.second}"

    // Simplified algebraic notation: no disambiguation when two identical
    // pieces can reach the same square, and promotion is always to a queen.
    private fun notationFor(piece: Piece, from: Pair<Int, Int>, to: Pair<Int, Int>, captured: Piece?): String {
        if (piece.type == PieceType.KING && abs(to.first - from.first) == 2) {
            return if (to.first > from.first) "O-O" else "O-O-O"
        }
        val isPawn = piece.type == PieceType.PAWN
        val letter = when (piece.type) {
            PieceType.KING -> "K"
            PieceType.QUEEN -> "Q"
            PieceType.ROOK -> "R"
            PieceType.BISHOP -> "B"
            PieceType.KNIGHT -> "N"
            PieceType.PAWN -> ""
        }
        val start = if (isPawn && captured != null) "${'a' + from.first}" else letter
        val capture = if (captured != null) "x" else ""
        val promotion = if (isPawn && (to.second == 0 || to.second == 7)) "=Q" else ""
        return start + capture + squareName(to) + promotion
    }
}