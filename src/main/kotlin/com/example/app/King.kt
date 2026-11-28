package com.example.app

class King(
    override val board: Board,
    override val color: PieceColor,
    override var position: Pair<Int, Int>,
) : Piece(board, color, position) {
    override val type: PieceType = PieceType.KING

    private val directions = listOf(
        Pair(0, 1),
        Pair(1, 1),
        Pair(1, 0),
        Pair(1, -1),
        Pair(0, -1),
        Pair(-1, -1),
        Pair(-1, 0),
        Pair(-1, 1),
    )
    private val oppositeColor = if (color == PieceColor.WHITE) PieceColor.BLACK else PieceColor.WHITE
    var hasMoved = false

    override fun canMoveTo(): ArrayList<Pair<Int, Int>> {
        val validMoves = ArrayList<Pair<Int, Int>>()

        for ((deltaX, deltaY) in directions) {
            val move = Pair(position.first + deltaX, position.second + deltaY)
            if (move.first !in 0..7 || move.second !in 0..7) continue
            if (board.pieceAtPosition(move)?.color == color) continue
            if (board.spotIsThreatenedByColor(move, oppositeColor)) continue
            validMoves.add(move)
        }

        validMoves.addAll(castlingMoves())
        return validMoves
    }

    private fun castlingMoves(): List<Pair<Int, Int>> {
        val homeRank = if (color == PieceColor.WHITE) 7 else 0
        if (hasMoved || position != Pair(4, homeRank)) return emptyList()
        if (board.spotIsThreatenedByColor(position, oppositeColor)) return emptyList()

        val moves = mutableListOf<Pair<Int, Int>>()
        val leftRook = board.pieceAtPosition(Pair(0, homeRank)) as? Rook
        if (leftRook?.color == color && !leftRook.hasMoved &&
            (1..3).all { board.spotIsFree(Pair(it, homeRank)) } &&
            (2..3).none { board.spotIsThreatenedByColor(Pair(it, homeRank), oppositeColor) }
        ) {
            moves.add(Pair(2, homeRank))
        }

        val rightRook = board.pieceAtPosition(Pair(7, homeRank)) as? Rook
        if (rightRook?.color == color && !rightRook.hasMoved &&
            (5..6).all { board.spotIsFree(Pair(it, homeRank)) } &&
            (5..6).none { board.spotIsThreatenedByColor(Pair(it, homeRank), oppositeColor) }
        ) {
            moves.add(Pair(6, homeRank))
        }

        return moves
    }

    override fun moveTo(position: Pair<Int, Int>) {
        val origin = this.position
        super.moveTo(position)

        if (kotlin.math.abs(position.first - origin.first) == 2) {
            val rookFrom = if (position.first < origin.first) Pair(0, origin.second) else Pair(7, origin.second)
            val rookTo = if (position.first < origin.first) Pair(3, origin.second) else Pair(5, origin.second)
            val rook = board.pieceAtPosition(rookFrom) as? Rook
                ?: error("Castling rook is missing")
            board.movePiece(rook, rookTo)
            rook.hasMoved = true
        }

        hasMoved = true
    }

    override fun threatens(): ArrayList<Pair<Int, Int>> = ArrayList(
        directions.mapNotNull { (deltaX, deltaY) ->
            val square = Pair(position.first + deltaX, position.second + deltaY)
            square.takeIf { it.first in 0..7 && it.second in 0..7 }
        },
    )
}
