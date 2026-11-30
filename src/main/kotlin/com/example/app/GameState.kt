package com.example.app

import kotlin.math.abs

enum class GameStatus { IN_PROGRESS, CHECK, CHECKMATE, STALEMATE }

fun PieceColor.opposite(): PieceColor =
    if (this == PieceColor.WHITE) PieceColor.BLACK else PieceColor.WHITE

/**
 * Holds the state of one chess game: the board, whose turn it is, the game
 * status, the move history, and the extra state needed for special moves.
 *
 * Special-move state:
 * Castling rights live in King.hasMoved and Rook.hasMoved.
 * The en passant target square lives on the Board (board.enPassantTarget),
 * so Pawn can read it. GameState updates it after every move.
 */
class GameState(val board: Board = Board().apply { initBoard() }) {

    // Only this class can change these
    var currentTurn: PieceColor = PieceColor.WHITE
        private set

    var status: GameStatus = GameStatus.IN_PROGRESS
        private set

    // Square a pawn just skipped over with a two-square move, or null
    val enPassantTarget: Pair<Int, Int>?
        get() = board.enPassantTarget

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
     * @param promotion what a pawn becomes if this move takes it to the last
     * row: QUEEN, ROOK, BISHOP or KNIGHT. Ignored for every other move.
     * @return true if the move was played; false if it was rejected, in which
     * case nothing about the game has changed.
     */
    fun makeMove(
        from: Pair<Int, Int>,
        to: Pair<Int, Int>,
        promotion: PieceType = PieceType.QUEEN
    ): 
    Boolean {
        if (isGameOver) return false
        if (!onBoard(from) || !onBoard(to)) return false
        if (promotion !in PROMOTION_CHOICES) return false

        val piece = board.pieceAtPosition(from) ?: return false
        if (piece.color != currentTurn) return false
        if (to !in legalMoves(piece)) return false

        // Gather what we need before the move changes the board
        val captured = board.pieceAtPosition(to)
        val isCapture = captured != null || enPassantVictim(piece, from, to) != null
        val isPawn = piece.type == PieceType.PAWN
        val notation = notationFor(piece, from, to, isCapture, promotion)
        val mover = piece.color

        if (piece is Pawn) piece.moveTo(to, promotion) else piece.moveTo(to)

        // Set after the move so it is only available for the very next move
        board.enPassantTarget =
            if (isPawn && abs(to.second - from.second) == 2) Pair(from.first, (from.second + to.second) / 2)
            else null
        halfmoveClock = if (isPawn || isCapture) 0 else halfmoveClock + 1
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

            // En passant removes a pawn that is not on the destination square
            val victim = enPassantVictim(piece, origin, dest)

            // Try the move, look at the result, then put everything back
            if (victim != null) board.capture(victim)
            board.movePiece(piece, dest)
            val safe = !isInCheck(piece.color)
            board.movePiece(piece, origin)
            if (target != null) board.placePiece(target, dest)
            if (victim != null) board.placePiece(victim, victim.position)
            safe
        }
    }

    // The pawn that would be captured by this move if it is an en passant
    // capture (a pawn moving diagonally onto an empty square), otherwise null.
    private fun enPassantVictim(piece: Piece, from: Pair<Int, Int>, to: Pair<Int, Int>): Piece? {
        if (piece.type != PieceType.PAWN || from.first == to.first) return null
        if (board.pieceAtPosition(to) != null) return null
        return board.pieceAtPosition(Pair(to.first, from.second))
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

    private fun letterFor(type: PieceType): String = when (type) {
        PieceType.KING -> "K"
        PieceType.QUEEN -> "Q"
        PieceType.ROOK -> "R"
        PieceType.BISHOP -> "B"
        PieceType.KNIGHT -> "N"
        PieceType.PAWN -> ""
    }

    // Simplified algebraic notation: no disambiguation when two identical
    // pieces can reach the same square.
    private fun notationFor(
        piece: Piece,
        from: Pair<Int, Int>,
        to: Pair<Int, Int>,
        isCapture: Boolean,
        promotion: PieceType
    ): 
    String {
        if (piece.type == PieceType.KING && abs(to.first - from.first) == 2) {
            return if (to.first > from.first) "O-O" else "O-O-O"
        }
        val isPawn = piece.type == PieceType.PAWN
        val start = if (isPawn && isCapture) "${'a' + from.first}" else letterFor(piece.type)
        val capture = if (isCapture) "x" else ""
        val promoted = if (isPawn && (to.second == 0 || to.second == 7)) "=${letterFor(promotion)}" else ""
        return start + capture + squareName(to) + promoted
    }

    private companion object {
        val PROMOTION_CHOICES = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)
    }
}