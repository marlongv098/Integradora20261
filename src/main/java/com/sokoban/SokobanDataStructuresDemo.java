package com.sokoban;

import com.sokoban.ds.*;
import com.sokoban.hash.ZobristHasher;
import com.sokoban.model.*;

import java.util.*;

/**
 * Demo de integración: las 4 estructuras de datos trabajando juntas.
 *
 * <pre>
 * Flujo del juego:
 *   Teclado → InputBuffer → GameEngine → UndoStack
 *                               │
 *                      TranspositionTable (ciclos/IA)
 *                               │
 *                           Leaderboard (fin de nivel)
 * </pre>
 *
 * Ejecutar con: {@code java -jar target/sokoban-ds-1.0.0-SNAPSHOT.jar}
 */
public class SokobanDataStructuresDemo {

    public static void main(String[] args) {
        System.out.println("=== DEMO: Sokoban - Estructuras de Datos ===\n");

        final int ROWS = 8, COLS = 8;
        ZobristHasher hasher = new ZobristHasher(ROWS, COLS, 42L);

        Position      initialPlayer = new Position(3, 3);
        Set<Position> initialBoxes  = new HashSet<>(Arrays.asList(
                new Position(3, 5), new Position(4, 4)));
        GameState initialState = GameState.initial(initialPlayer, initialBoxes);

        TranspositionTable transTable   = new TranspositionTable(hasher, 1024);
        UndoStack          undoStack    = new UndoStack();
        Leaderboard        leaderboard  = new Leaderboard(5);
        InputBuffer        inputBuffer  = new InputBuffer(16);

        System.out.println("Estado inicial: " + initialState + "\n");

        // ── 1. InputBuffer ───────────────────────────────────────────────
        System.out.println("─── 1. InputBuffer (Cola FIFO) ───");
        inputBuffer.enqueue(Command.MOVE_RIGHT);
        inputBuffer.enqueue(Command.MOVE_RIGHT);
        inputBuffer.enqueue(Command.MOVE_UP);
        inputBuffer.enqueue(Command.UNDO);
        System.out.println("Encolados 4 comandos: " + inputBuffer);

        // ── 2. Game Loop con UndoStack + TranspositionTable ──────────────
        System.out.println("\n─── 2. Game Loop con UndoStack + TranspositionTable ───");
        GameState currentState = initialState;
        transTable.markVisited(currentState);
        System.out.println("Estado inicial marcado como visitado.");

        while (!inputBuffer.isEmpty()) {
            Command cmd = inputBuffer.dequeue();
            System.out.println("\nProcesando: " + cmd);

            if (cmd == Command.UNDO) {
                if (undoStack.canUndo()) {
                    currentState = undoStack.undo();
                    System.out.println("  [UNDO] Restaurado a: " + currentState);
                } else {
                    System.out.println("  [UNDO] Pila vacía — nada que deshacer.");
                }
                continue;
            }

            if (!cmd.isMovement()) continue;

            int[] delta = cmd.toDelta();
            Position newPlayer = currentState.getPlayer().translate(delta[0], delta[1]);

            if (newPlayer.row < 0 || newPlayer.row >= ROWS ||
                newPlayer.col < 0 || newPlayer.col >= COLS) {
                System.out.println("  [BLOCKED] Fuera del tablero.");
                continue;
            }

            GameState newState = currentState.withPlayer(newPlayer, 50L);

            if (transTable.checkAndMark(newState)) {
                System.out.println("  [TRANSPOSITION] Ciclo detectado — ignorado.");
                continue;
            }

            undoStack.push(currentState);
            currentState = newState;
            System.out.println("  [MOVED] " + currentState);
        }

        System.out.println("\nEstado final:        " + currentState);
        System.out.println("UndoStack:           " + undoStack);
        System.out.println("TranspositionTable:  " + transTable);

        // ── 3. Leaderboard ───────────────────────────────────────────────
        System.out.println("\n─── 3. Leaderboard (PriorityQueue Top-5) ───");
        PlayerResult[] resultados = {
                new PlayerResult("Alice",   "nivel-01", 42, 12, 180_000L),
                new PlayerResult("Bob",     "nivel-01", 38, 10, 210_000L),
                new PlayerResult("Charlie", "nivel-01", 55, 18, 150_000L),
                new PlayerResult("Diana",   "nivel-01", 30,  9, 320_000L),
                new PlayerResult("Eve",     "nivel-01", 30,  8, 290_000L),
                new PlayerResult("Frank",   "nivel-01", 67, 22, 130_000L),
                new PlayerResult("Grace",   "nivel-01", 35, 11, 260_000L),
                new PlayerResult("Hank",    "nivel-01", 29, 10, 400_000L),
        };
        for (PlayerResult r : resultados) {
            boolean califica = leaderboard.wouldQualify(r);
            leaderboard.addResult(r);
            System.out.printf("  %-7s movs=%-3d empujes=%-2d  %s%n",
                    r.getPlayerName(), r.getMoveCount(), r.getPushCount(),
                    califica ? "[CALIFICA]" : "[no califica]");
        }
        System.out.println("\n" + leaderboard);

        // ── Resumen de complejidad ────────────────────────────────────────
        System.out.println("─── Complejidad ───");
        System.out.println("InputBuffer  enqueue/dequeue : O(1) amortizado");
        System.out.println("UndoStack    push/undo       : O(1) amortizado");
        System.out.println("TransTable   checkAndMark    : O(B) — B = #cajas");
        System.out.println("Leaderboard  addResult       : O(log K) — K = tamaño ranking");
        System.out.println("Leaderboard  getTopK         : O(K log K)");
    }
}
