package com.example.app

class Board {
    // Coordinates use Pair(x, y), so access the array as positions[x][y].
    private val positions: Array<Array<Piece?>> = Array(8) { arrayOfNulls<Piece>(8) }

    // Square a pawn just skipped over with a two-square move, or null.
    // GameState updates this after every move; Pawn reads it for en passant.
    var enPassantTarget: Pair<Int, Int>? = null

    fun initBoard() {
        enPassantTarget = null
        for (column in 0..7) {
            positions[column].fill(null)
            positions[column][6] = Pawn(this, PieceColor.WHITE, Pair(column, 6))
            positions[column][1] = Pawn(this, PieceColor.BLACK, Pair(column, 1))
        }

        val backRank = listOf(
            PieceType.ROOK,
            PieceType.KNIGHT,
            PieceType.BISHOP,
            PieceType.QUEEN,
            PieceType.KING,
            PieceType.BISHOP,
            PieceType.KNIGHT,
            PieceType.ROOK,
        )

        for (column in 0..7) {
            positions[column][7] = createPiece(backRank[column], PieceColor.WHITE, Pair(column, 7))
            positions[column][0] = createPiece(backRank[column], PieceColor.BLACK, Pair(column, 0))
        }
    }

    fun spotIsFree(position: Pair<Int, Int>): Boolean = pieceAtPosition(position) == null

    fun spotIsOccupied(position: Pair<Int, Int>): Boolean = !spotIsFree(position)

    fun pieceAtPosition(position: Pair<Int, Int>): Piece? {
        require(isOnBoard(position)) { "Position out of bounds: $position" }
        return positions[position.first][position.second]
    }

    fun capture(position: Pair<Int, Int>) {
        require(isOnBoard(position)) { "Position out of bounds: $position" }
        positions[position.first][position.second] = null
    }

    fun capture(piece: Piece) {
        val position = piece.position
        if (isOnBoard(position) && positions[position.first][position.second] === piece) {
            capture(position)
        }
    }

    /** Moves a piece in the board array and clears its previous square. */
    fun movePiece(piece: Piece, destination: Pair<Int, Int>) {
        require(isOnBoard(destination)) { "Position out of bounds: $destination" }

        val origin = piece.position
        require(isOnBoard(origin) && positions[origin.first][origin.second] === piece) {
            "The piece is not present at its recorded position: $origin"
        }
        require(positions[destination.first][destination.second]?.color != piece.color) {
            "Cannot capture a piece of the same color"
        }
        require(positions[destination.first][destination.second]?.type != PieceType.KING) {
            "A king is put in check, not captured"
        }

        positions[origin.first][origin.second] = null
        positions[destination.first][destination.second] = piece
        piece.position = destination
    }

    /** Puts a piece on a square and updates the piece's recorded position. */
    fun placePiece(piece: Piece, position: Pair<Int, Int>) {
        require(isOnBoard(position)) { "Position out of bounds: $position" }
        positions[position.first][position.second] = piece
        piece.position = position
    }

    fun promote(piece: Piece, promoteTo: PieceType = PieceType.QUEEN) {
        require(piece.type == PieceType.PAWN) { "Only pawns can be promoted" }
        require(piece.position.second == 0 || piece.position.second == 7) {
            "A pawn can only be promoted on the opposite end of the board"
        }
        require(promoteTo in PROMOTION_CHOICES) { "A pawn cannot promote to $promoteTo" }

        val (x, y) = piece.position
        val promoted = createPiece(promoteTo, piece.color, piece.position)
        // A promoted rook must never count as an unmoved rook for castling
        if (promoted is Rook) promoted.hasMoved = true
        positions[x][y] = promoted
    }

    fun spotIsThreatenedByColor(spot: Pair<Int, Int>, color: PieceColor): Boolean {
        require(isOnBoard(spot)) { "Position out of bounds: $spot" }

        for (x in 0..7) {
            for (y in 0..7) {
                val piece = positions[x][y]
                if (piece != null && piece.color == color && spot in piece.threatens()) {
                    return true
                }
            }
        }
        return false
    }

    fun copyBoard(): Board {
        val newBoard = Board()
        for (x in 0..7) {
            for (y in 0..7) {
                val piece = positions[x][y] ?: continue
                val copiedPiece = newBoard.createPiece(piece.type, piece.color, Pair(x, y))
                when (piece) {
                    is Pawn -> (copiedPiece as Pawn).hasMoved = piece.hasMoved
                    is Rook -> (copiedPiece as Rook).hasMoved = piece.hasMoved
                    is King -> (copiedPiece as King).hasMoved = piece.hasMoved
                    else -> {}
                }
                newBoard.positions[x][y] = copiedPiece
            }
        }
        newBoard.enPassantTarget = enPassantTarget
        return newBoard
    }


    private fun isOnBoard(position: Pair<Int, Int>): Boolean =
        position.first in 0..7 && position.second in 0..7

    private fun createPiece(type: PieceType, color: PieceColor, position: Pair<Int, Int>): Piece = when (type) {
        PieceType.KING -> King(this, color, position)
        PieceType.QUEEN -> Queen(this, color, position)
        PieceType.BISHOP -> Bishop(this, color, position)
        PieceType.KNIGHT -> Knight(this, color, position)
        PieceType.ROOK -> Rook(this, color, position)
        PieceType.PAWN -> Pawn(this, color, position)
    }

    private companion object {
        val PROMOTION_CHOICES = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)
    }
}