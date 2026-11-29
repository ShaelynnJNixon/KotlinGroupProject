package com.example.app

data class Move(val from: Pair<Int, Int>, val to: Pair<Int, Int>)

fun opposite(color: PieceColor): PieceColor =
    if (color == PieceColor.WHITE) PieceColor.BLACK else PieceColor.WHITE

fun pieceVals(type: PieceType): Int = when (type) {
    PieceType.PAWN -> 10
    PieceType.KNIGHT -> 30
    PieceType.BISHOP -> 30
    PieceType.ROOK -> 50
    PieceType.QUEEN -> 90
    PieceType.KING -> 0
}

fun Board.allPieces(): List<Piece> =
    (0..7).flatMap { x -> (0..7).mapNotNull { y -> pieceAtPosition(Pair(x,y)) }}

fun Board.isKingChecked(color: PieceColor): Boolean {
    val king = allPieces().firstOrNull {it.type == PieceType.KING && it.color == color} ?: return true
    return spotIsThreatenedByColor(king.position, opposite(color))
}

fun Board.checkNextMoves(move: Move): Board {
    val tempBoard = copyBoard()
    tempBoard.pieceAtPosition(move.from)!!.moveTo(move.to)
    return tempBoard
}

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

fun bestMove(board: Board, color: PieceColor, onProgress: (done: Int, total: Int) -> Unit = { _, _ ->}): Move? {
    val opponent = opposite(color)
    var bestMove: Move? = null
    var bestPoints = Int.MIN_VALUE

    val currentMoves = board.allLegalMoves(color)
    for((index, currentMove) in currentMoves.withIndex()) {
        val afterMove = board.checkNextMoves(currentMove)
        val replies = afterMove.allLegalMoves(opponent)

        val worstMove = if (replies.isEmpty()) {
            if (afterMove.isKingChecked(opponent)) 100_000 else 0
        } else {
            replies.minOf { reply ->
                afterMove.checkNextMoves(reply).positionScore(color)
            }
        }
        if (worstMove > bestPoints) {
            bestPoints = worstMove
            bestMove = currentMove
        }
        onProgress(index + 1, currentMoves.size)
    }
    return bestMove
}