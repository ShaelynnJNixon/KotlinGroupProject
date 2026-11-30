package com.example.app

// Shared helpers for the board and piece tests.
// GameStateTest.kt has its own copy so the names here are different in case
// we end up deleting it

//Column 0 is file a row 0 is rank 8.
internal fun sqr(name: String): Pair<Int, Int> = Pair(name[0] - 'a', 8 - (name[1] - '0'))

// Turns positions back into square names, can test
// against a readable list such as listOf("e3", "e4").
internal fun names(squares: Collection<Pair<Int, Int>>): List<String> =
    squares.map { "${'a' + it.first}${8 - it.second}" }.sorted()

// Puts a new piece on a board and returns it.
internal fun Board.add(type: PieceType, color: PieceColor, square: String): Piece {
    val position = sqr(square)
    val piece: Piece = when (type) {
        PieceType.KING -> King(this, color, position)
        PieceType.QUEEN -> Queen(this, color, position)
        PieceType.ROOK -> Rook(this, color, position)
        PieceType.BISHOP -> Bishop(this, color, position)
        PieceType.KNIGHT -> Knight(this, color, position)
        PieceType.PAWN -> Pawn(this, color, position)
    }
    placePiece(piece, position)
    return piece
}