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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.text.platform.SystemFont
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex

private const val BOARD_SIZE = 8
private val BOT_COLOR = PieceColor.BLACK
private const val MIN_THINK_TIME = 500L
private const val PIECE_SLIDE_MS = 150

private val LightSquare = Color(0xFFEEEED2)
private val DarkSquare = Color(0xFF769656)
private val SelectSquare = Color(0xFFF6F669)
private val MoveDot = Color(0x55000000)
private val CaptureColor = Color(0x99E57373)
private val LastMoveColor = Color(0x80BACA44)

@OptIn(ExperimentalTextApi::class)
private val PieceFont = FontFamily(SystemFont("Segoe UI Symbol"))

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Chess Engine",
        state = rememberWindowState(size = DpSize(720.dp, 800.dp)),
    ) {
        MaterialTheme {
            ChessBoardScreen()
        }
    }
}

@Composable
private fun ChessBoardScreen() {
    val board = remember { Board().apply { initBoard() } }
    val scope = rememberCoroutineScope()
    var squares by remember { mutableStateOf(board.snapshot()) }
    var currentTurn by remember { mutableStateOf(PieceColor.WHITE) }
    var selectedSquare by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var legalMoves by remember { mutableStateOf(emptySet<Pair<Int, Int>>()) }
    var gameEnd by remember { mutableStateOf<String?>(null)}
    var previousMove by remember { mutableStateOf<Move?>(null)}
    var isBotThinking by remember { mutableStateOf(false) }

    val inCheck = squares.asSequence()
        .flatten()
        .firstOrNull { it != null && it.type == PieceType.KING && it.color == currentTurn }
        ?.let { king ->
            val opposingColor = if (currentTurn == PieceColor.WHITE) PieceColor.BLACK else PieceColor.WHITE
            board.spotIsThreatenedByColor(king.position, opposingColor)
        } ?: false


    val status = when {
        gameEnd != null -> gameEnd!!
        isBotThinking -> "${BOT_COLOR.displayName()} is thinking\u2026"
        else -> "${currentTurn.displayName()} to move${if (inCheck) " \u2014 Check" else ""}"
    }

    fun gameFinishedCheck(colorToMove: PieceColor) {
        if (board.allLegalMoves(colorToMove).isEmpty()) {
            gameEnd = if (board.isKingChecked(colorToMove)) {
                "Checkmate \u2014 ${opposite(colorToMove).displayName()} wins"
            } else {
                "Stalemate \u2014 draw"
            }
        }
    }

    fun BoStartTurn(){
        isBotThinking = true
        scope.launch {
            val startTime = System.currentTimeMillis()
            val move = withContext(Dispatchers.Default) {
                bestMove(board, BOT_COLOR)
            }
            val elapsed = System.currentTimeMillis() - startTime
            if (elapsed < MIN_THINK_TIME) delay(MIN_THINK_TIME - elapsed)

            if (move != null) {
                board.pieceAtPosition(move.from)?.moveTo(move.to)
                previousMove = move
            }
            currentTurn = opposite(BOT_COLOR)
            squares = board.snapshot()
            isBotThinking = false
            gameFinishedCheck(currentTurn)
        }
    }

    fun onSquareClick(position: Pair<Int, Int>) {
        if (isBotThinking || gameEnd != null || currentTurn == BOT_COLOR) return

        val (column, row) = position
        val clickedPiece = squares[row][column]
        val currentSelection = selectedSquare

        if (currentSelection != null && position in legalMoves) {
            val movingPiece = board.pieceAtPosition(currentSelection)
            if (movingPiece != null && movingPiece.color == currentTurn) {
                movingPiece.moveTo(position)
                previousMove = Move(currentSelection, position)
                currentTurn = BOT_COLOR
                squares = board.snapshot()
            }
            selectedSquare = null
            legalMoves = emptySet()
            gameFinishedCheck(BOT_COLOR)
            if (gameEnd == null) BoStartTurn()
        } else if (clickedPiece != null && clickedPiece.color == currentTurn) {
            selectedSquare = position
            legalMoves = board.allLegalMoves(currentTurn)
                .filter { it.from == position }
                .map { it.to }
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

            Column(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .widthIn(max = 640.dp)
                    .aspectRatio(1f),
            ) {
                for (row in 0 until BOARD_SIZE) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .zIndex(if (previousMove?.to?.second == row) 1f else 0f)
                    ) {
                        for (column in 0 until BOARD_SIZE) {
                            val position = Pair(column, row)
                            val piece = squares[row][column]
                            val isSelected = selectedSquare == position
                            val isLegalMove = position in legalMoves
                            val baseColor = if ((row + column) % 2 == 0) LightSquare else DarkSquare
                            val overlayColor = when {
                                isSelected -> SelectSquare
                                isLegalMove && piece != null -> CaptureColor
                                previousMove?.from == position || previousMove?.to == position -> LastMoveColor
                                else -> Color.Transparent
                            }
                            val slideFrom = previousMove?.takeIf { it.to == position }?.slideOffset()

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .zIndex(if (slideFrom != null) 1f else 0f)
                                    .background(baseColor)
                                    .background(overlayColor)
                                    .clickable { onSquareClick(position) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (piece != null) {
                                    PieceView(piece, slideFrom)
                                } else if (isLegalMove) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .background(MoveDot, CircleShape),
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

private fun Board.snapshot(): List<List<Piece?>> =
    (0 until BOARD_SIZE).map { row ->
        (0 until BOARD_SIZE).map { column -> pieceAtPosition(Pair(column, row)) }
    }

private fun Piece.filledInGlyph(): String = when (type) {
    PieceType.KING -> "\u265A"
    PieceType.QUEEN -> "\u265B"
    PieceType.ROOK -> "\u265C"
    PieceType.BISHOP -> "\u265D"
    PieceType.KNIGHT -> "\u265E"
    PieceType.PAWN -> "\u265F"
} + "\uFE0E"

private fun Piece.outlineGlyph(): String = when (type) {
    PieceType.KING -> "\u2654"
    PieceType.QUEEN -> "\u2655"
    PieceType.ROOK -> "\u2656"
    PieceType.BISHOP -> "\u2657"
    PieceType.KNIGHT -> "\u2658"
    PieceType.PAWN -> "\u2659"
} + "\uFE0E"

private fun PieceColor.displayName(): String = when (this) {
    PieceColor.WHITE -> "White"
    PieceColor.BLACK -> "Black"
}

@Composable
private fun PieceView(piece: Piece, slideFrom: Offset?) {
    val slide = remember(piece, slideFrom) {
        Animatable(slideFrom ?: Offset.Zero, Offset.VectorConverter)
    }

    LaunchedEffect(slide) {
        slide.animateTo(Offset.Zero, tween(PIECE_SLIDE_MS, easing=FastOutSlowInEasing))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationX = slide.value.x * size.width
                translationY = slide.value.y * size.height
            },
        contentAlignment = Alignment.Center,
    ) {
        if (piece.color == PieceColor.WHITE) {
            Text(
                text = piece.filledInGlyph(),
                color = Color.White,
                fontSize = 50.sp,
                fontFamily = PieceFont
            )
            Text(
                text = piece.outlineGlyph(),
                color = Color.Black,
                fontSize = 50.sp,
                fontFamily = PieceFont
            )
        } else {
            Text(
                text = piece.filledInGlyph(),
                color = Color.Black,
                fontSize = 50.sp,
                fontFamily = PieceFont
            )
        }
    }
}

private fun Move.slideOffset(): Offset =
    Offset((from.first - to.first).toFloat(), (from.second - to.second).toFloat())