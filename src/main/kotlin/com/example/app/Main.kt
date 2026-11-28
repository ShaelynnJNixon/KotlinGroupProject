package com.example.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

private const val BOARD_SIZE = 8

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Chess Board",
        state = rememberWindowState(size = DpSize(720.dp, 780.dp)),
    ) {
        MaterialTheme {
            ChessBoardScreen()
        }
    }
}

@Composable
private fun ChessBoardScreen() {
    val board = remember { Board().apply { initBoard() } }
    var squares by remember { mutableStateOf(board.snapshot()) }
    var currentTurn by remember { mutableStateOf(PieceColor.WHITE) }
    var selectedSquare by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var legalMoves by remember { mutableStateOf(emptySet<Pair<Int, Int>>()) }

    val inCheck = squares.asSequence()
        .flatten()
        .firstOrNull { it != null && it.type == PieceType.KING && it.color == currentTurn }
        ?.let { king ->
            val opposingColor = if (currentTurn == PieceColor.WHITE) PieceColor.BLACK else PieceColor.WHITE
            board.spotIsThreatenedByColor(king.position, opposingColor)
        } ?: false
    val status = "${currentTurn.displayName()} to move${if (inCheck) " — Check" else ""}"

    fun onSquareClick(position: Pair<Int, Int>) {
        val (column, row) = position
        val clickedPiece = squares[row][column]
        val currentSelection = selectedSquare

        if (currentSelection != null && position in legalMoves) {
            val movingPiece = board.pieceAtPosition(currentSelection)
            if (movingPiece != null && movingPiece.color == currentTurn) {
                movingPiece.moveTo(position)
                currentTurn = if (currentTurn == PieceColor.WHITE) PieceColor.BLACK else PieceColor.WHITE
                squares = board.snapshot()
            }
            selectedSquare = null
            legalMoves = emptySet()
        } else if (clickedPiece != null && clickedPiece.color == currentTurn) {
            selectedSquare = position
            legalMoves = clickedPiece.canMoveTo()
                .filter { target -> board.pieceAtPosition(target)?.type != PieceType.KING }
                .toSet()
        } else {
            selectedSquare = null
            legalMoves = emptySet()
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = status,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Select a piece, then choose a highlighted square",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 6.dp, bottom = 18.dp),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .widthIn(max = 640.dp)
                    .aspectRatio(1f),
            ) {
                for (row in 0 until BOARD_SIZE) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (column in 0 until BOARD_SIZE) {
                            val position = Pair(column, row)
                            val piece = squares[row][column]
                            val isSelected = selectedSquare == position
                            val isLegalMove = position in legalMoves
                            val squareColor = when {
                                isSelected -> Color(0xFFFFC107)
                                isLegalMove -> Color(0xFF81C784)
                                (row + column) % 2 == 0 -> Color.White
                                else -> Color.Black
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(squareColor)
                                    .clickable { onSquareClick(position) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (piece != null) {
                                    val pieceColor = if (piece.color == PieceColor.WHITE) Color.White else Color.Black
                                    val medallionColor = if (piece.color == PieceColor.WHITE) Color.Black else Color.White
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .background(medallionColor, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = piece.glyph(),
                                            color = pieceColor,
                                            fontSize = 31.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun Board.snapshot(): List<List<Piece?>> =
    (0 until BOARD_SIZE).map { row ->
        (0 until BOARD_SIZE).map { column -> pieceAtPosition(Pair(column, row)) }
    }

private fun Piece.glyph(): String = when (type) {
    PieceType.KING -> if (color == PieceColor.WHITE) "♔" else "♚"
    PieceType.QUEEN -> if (color == PieceColor.WHITE) "♕" else "♛"
    PieceType.ROOK -> if (color == PieceColor.WHITE) "♖" else "♜"
    PieceType.BISHOP -> if (color == PieceColor.WHITE) "♗" else "♝"
    PieceType.KNIGHT -> if (color == PieceColor.WHITE) "♘" else "♞"
    PieceType.PAWN -> if (color == PieceColor.WHITE) "♙" else "♟"
}

private fun PieceColor.displayName(): String = when (this) {
    PieceColor.WHITE -> "White"
    PieceColor.BLACK -> "Black"
}
