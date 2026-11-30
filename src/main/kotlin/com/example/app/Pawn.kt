package com.example.app

class Pawn(override val board: Board, override val color: PieceColor, override var position: Pair<Int, Int>) : Piece(board, color, position) {
    override val type: PieceType = PieceType.PAWN

    // White pawns move toward row 0; black pawns move toward row 7.
    val verticalDirection = if (color == PieceColor.WHITE) -1 else 1
    var hasMoved = false // Used when determining if the pawn can move 2 spots for its first move

    override fun canMoveTo(): ArrayList<Pair<Int, Int>> {
        val validMoves = ArrayList<Pair<Int, Int>>()
        val (x, y) = position
        val oneStep = Pair(x, y + verticalDirection)

        if (oneStep.second in 0..7 && board.spotIsFree(oneStep)) {
            validMoves.add(oneStep)

            val startingRow = if (color == PieceColor.WHITE) 6 else 1
            val twoStep = Pair(x, y + (2 * verticalDirection))
            if (!hasMoved && y == startingRow && board.spotIsFree(twoStep)) {
                validMoves.add(twoStep)
            }
        }

        for (deltaX in listOf(-1, 1)) {
            val captureSquare = Pair(x + deltaX, y + verticalDirection)
            if (captureSquare.first in 0..7 && captureSquare.second in 0..7) {
                val otherPiece = board.pieceAtPosition(captureSquare)
                if (otherPiece != null && otherPiece.color != color) {
                    validMoves.add(captureSquare)
                } else if (otherPiece == null && captureSquare == board.enPassantTarget) {
                    // En passant the pawn that just skipped past sits beside this pawn
                    val adjacent = board.pieceAtPosition(Pair(captureSquare.first, y))
                    if (adjacent != null && adjacent.type == PieceType.PAWN && adjacent.color != color) {
                        validMoves.add(captureSquare)
                    }
                }
            }
        }

        return validMoves
    }

    override fun moveTo(position: Pair<Int, Int>) = moveTo(position, PieceType.QUEEN)

    /**
     * Moves the pawn, handling en passant captures and promotion.
     * @param promoteTo the piece to promote to if the pawn reaches the last row
     */
    fun moveTo(position: Pair<Int, Int>, promoteTo: PieceType) {
        // A diagonal move onto an empty square can only be en passant
        val isEnPassant = position.first != this.position.first && board.spotIsFree(position)
        val capturedSquare = Pair(position.first, this.position.second)

        super.moveTo(position)
        if (isEnPassant) board.capture(capturedSquare)

        hasMoved = true
        if (position.second == 0 || position.second == 7) {
            board.promote(this, promoteTo)
        }
    }

    override fun threatens(): ArrayList<Pair<Int, Int>> {
        val threatens = ArrayList<Pair<Int, Int>>()
        val targetY = position.second + verticalDirection
        if (targetY in 0..7) {
            if (position.first - 1 in 0..7) {
                threatens.add(Pair(position.first - 1, targetY))
            }
            if (position.first + 1 in 0..7) {
                threatens.add(Pair(position.first + 1, targetY))
            }
        }
        return threatens
    }

    /**
     * Promotes this pawn after it has reached the end of the board
     */
    fun promote() {
        board.promote(this)
    }
}