package com.example.app

data class Move(val from: Pair<Int, Int>, val to: Pair<Int, Int>)

fun opposite(color: PieceColor): PieceColor =
    if (color == PieceColor.WHITE) PieceColor.BLACK else PieceColor.WHITE

fun pieceVals(type: PieceType): Int = when (type) { // Piece value for trading logic
    PieceType.PAWN -> 10
    PieceType.KNIGHT -> 30
    PieceType.BISHOP -> 30
    PieceType.ROOK -> 50
    PieceType.QUEEN -> 90
    PieceType.KING -> 0 // king is 0 because bot should never make a move that puts their king in check (also does not currently see far enough to make decisions to keep king "safe")
}

fun Board.allPieces(): List<Piece> =
    (0..7).flatMap { x -> (0..7).mapNotNull { y -> pieceAtPosition(Pair(x,y)) }}

fun Board.isKingChecked(color: PieceColor): Boolean { // detect if the king is in check
    val king = allPieces().firstOrNull {it.type == PieceType.KING && it.color == color} ?: return true
    return spotIsThreatenedByColor(king.position, opposite(color))
}

fun Board.checkNextMoves(move: Move): Board {
    val tempBoard = copyBoard()
    tempBoard.pieceAtPosition(move.from)!!.moveTo(move.to)
    return tempBoard
}
// returns all legal moves for the color passed
fun Board.allLegalMoves(color: PieceColor): List<Move> =
    allPieces()
        .filter { it.color == color }
        .flatMap { piece ->
            piece.canMoveTo()
                .filter { target -> pieceAtPosition(target)?.type != PieceType.KING}
                .map { target -> Move(piece.position, target)}
        }
        .filter {move -> !checkNextMoves(move).isKingChecked(color) }


fun Board.positionScore(color: PieceColor): Int {
    var points = 0
    for (piece in allPieces()) {
        val sign = if (piece.color == color) 1 else -1
        val value = pieceVals(piece.type)

        points += sign * value

        if (spotIsThreatenedByColor(piece.position, opposite(piece.color))) {
            points -= sign*value/2
        }
    }
    return points
}

fun bestMove(board: Board, color: PieceColor): Move? {
    val opponent = opposite(color)
    var bestMove: Move? = null
    var bestPoints = Int.MIN_VALUE

    val currentMoves = board.allLegalMoves(color) //gets all moves currently leagl
    for((index, currentMove) in currentMoves.withIndex()) {
        val afterMove = board.checkNextMoves(currentMove) //makes a temp board to test moves on that shows a test move it could make
        val replies = afterMove.allLegalMoves(opponent) //then checks for responses from the opponent, recaptures etc

        val worstMove = if (replies.isEmpty()) {
            if (afterMove.isKingChecked(opponent)) 100_000 else 0 // if the king is checked and the replies is empty then that means checkmate is on the board and will be played (given the highest score)
        } else {
            replies.minOf { reply ->
                afterMove.checkNextMoves(reply).positionScore(color)
            }
        }
        if (worstMove > bestPoints) { // logic where if a new found move is better than the previous best move it gets replaced
            bestPoints = worstMove
            bestMove = currentMove
        }
    }
    return bestMove
}
