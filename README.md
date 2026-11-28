# Kotlin Desktop Chess Board

A Kotlin desktop chess board built with Compose Multiplatform. The GUI shows the current board, highlights moves for the selected piece, and displays whose turn it is.

## Requirements

- JDK 17 or newer
- Gradle 9.2.1 or newer

## Run

From the project folder in PowerShell:

```powershell
.\gradlew.bat run
```

Click one of the current player's pieces to select it, then click a highlighted square to move.

## Build a native installer

```powershell
.\gradlew.bat packageDistributionForCurrentOS
```

The installer is written under `build/compose/binaries`.

## Project layout

The piece model is in `src/main/kotlin/com/example/app/`; `Main.kt` connects it to the desktop UI.
