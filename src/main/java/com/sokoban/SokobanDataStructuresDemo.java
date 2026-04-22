package com.sokoban;

import com.sokoban.ds.*;
import com.sokoban.hash.ZobristHasher;
import com.sokoban.model.*;

import java.util.*;

/**
 * <h2>Demo de Integración: Las 4 Estructuras de Datos en Sokoban</h2>
 *
 * <p>Este archivo muestra cómo las 4 estructuras colaboran en el flujo
 * principal de un juego Sokoban. Puede usarse como punto de entrada
 * para pruebas manuales y demostración académica.
 *
 * <pre>
 * ┌─────────────────────────────────────────────────────────┐
 * │                  FLUJO DEL JUEGO                        │
 * │                                                         │
 * │  Teclado → InputBuffer → GameEngine → UndoStack         │
 * │                              │                          │
 * │                     TranspositionTable                  │
 * │                    (detecta ciclos/IA)                  │
 * │                              │                          │
 * │                         ¿Nivel completado?              │
 * │                              │                          │
 * │                          Leaderboard                    │
 * └─────────────────────────────────────────────────────────┘
 * </pre>
 */
public class SokobanDataStructuresDemo {

    public static void main(String[] args) {
        System.out.println("=== DEMO: Sokoban - Estructuras de Datos ===\n");

        // ─── Configuración del tablero de prueba ───────────────────────────
        // Tablero 8x8 simple para la demo
        final int ROWS = 8, COLS = 8;
        ZobristHasher hasher = new ZobristHasher(ROWS, COLS, 42L);

        // ─── Estado inicial ────────────────────────────────────────────────
        Position initialPlayer = new Position(3, 3);
        Set<Position> initialBoxes = new HashSet<>(Arrays.asList(
                new Position(3, 5),
                new Position(4, 4)
        ));
        GameState initialState = GameState.initial(initialPlayer, initialBoxes);

        // ─── Instanciar las 4 estructuras ──────────────────────────────────
        TranspositionTable transTable = new TranspositionTable(hasher, 1024);
        UndoStack          undoStack  = new UndoStack();
        Leaderboard        leaderboard = new Leaderboard(5); // top-5
        InputBuffer        inputBuffer = new InputBuffer(16); // max 16 comandos

        System.out.println("Estado inicial: " + initialState);
        System.out.println();

        // ════════════════════════════════════════════════════════════════════
        //  DEMO 1: InputBuffer — encolar comandos del jugador
        // ════════════════════════════════════════════════════════════════════
        System.out.println("─── 1. InputBuffer (Cola de comandos) ───");

        // Simular pulsación rápida de teclas
        inputBuffer.enqueue(Command.MOVE_RIGHT);
        inputBuffer.enqueue(Command.MOVE_RIGHT);
        inputBuffer.enqueue(Command.MOVE_UP);
        inputBuffer.enqueue(Command.UNDO);
        System.out.println("Encolados 4 comandos: " + inputBuffer);

        // ════════════════════════════════════════════════════════════════════
        //  DEMO 2: TranspositionTable + UndoStack — game loop con undo
        // ════════════════════════════════════════════════════════════════════
        System.out.println("\n─── 2. Game Loop con UndoStack + TranspositionTable ───");

        GameState currentState = initialState;
        transTable.markVisited(currentState);
        System.out.println("Estado inicial marcado como visitado.");

        // Procesar comandos del buffer
        while (!inputBuffer.isEmpty()) {
            Command cmd = inputBuffer.dequeue();
            System.out.println("\nProcesando comando: " + cmd);

            if (cmd == Command.UNDO) {
                // ── Undo: restaurar estado anterior ──
                if (undoStack.canUndo()) {
                    currentState = undoStack.undo();
                    System.out.println("  [UNDO] Restaurado a: " + currentState);
                } else {
                    System.out.println("  [UNDO] No hay movimientos para deshacer.");
                }
                continue;
            }

            if (!cmd.isMovement()) continue;

            // ── Calcular nuevo estado (solo movimiento del jugador, sin física de cajas) ──
            int[] delta = cmd.toDelta();
            Position newPlayer = currentState.getPlayer()
                    .translate(delta[0], delta[1]);

            // Validar dentro del tablero
            if (newPlayer.row < 0 || newPlayer.row >= ROWS ||
                    newPlayer.col < 0 || newPlayer.col >= COLS) {
                System.out.println("  [BLOCKED] Movimiento fuera del tablero.");
                continue;
            }

            GameState newState = currentState.withPlayer(newPlayer, 50L);

            // ── Verificar tabla de transposición ──
            if (transTable.checkAndMark(newState)) {
                System.out.println("  [TRANSPOSITION] Estado ya visitado → ciclo detectado, movimiento ignorado.");
                continue;
            }

            // ── Movimiento válido: guardar estado anterior en undo, avanzar ──
            undoStack.push(currentState);
            currentState = newState;
            System.out.println("  [MOVED] Nuevo estado: " + currentState);
        }

        System.out.println("\nEstado final: " + currentState);
        System.out.println("UndoStack: " + undoStack);
        System.out.println("TranspositionTable: " + transTable);

        // ════════════════════════════════════════════════════════════════════
        //  DEMO 3: Leaderboard — registrar resultados de partidas
        // ════════════════════════════════════════════════════════════════════
        System.out.println("\n─── 3. Leaderboard (Cola de Prioridad Top-5) ───");

        // Simular 8 partidas completadas con distintos puntajes
        PlayerResult[] resultados = {
                new PlayerResult("Alice",   "nivel-01", 42, 12, 180_000L),
                new PlayerResult("Bob",     "nivel-01", 38, 10, 210_000L),
                new PlayerResult("Charlie", "nivel-01", 55, 18, 150_000L),
                new PlayerResult("Diana",   "nivel-01", 30, 9,  320_000L),  // ← mejor movs
                new PlayerResult("Eve",     "nivel-01", 30, 8,  290_000L),  // ← igual movs, mejor empujes
                new PlayerResult("Frank",   "nivel-01", 67, 22, 130_000L),  // ← no califica
                new PlayerResult("Grace",   "nivel-01", 35, 11, 260_000L),
                new PlayerResult("Hank",    "nivel-01", 29, 10, 400_000L),  // ← mejor movs
        };

        for (PlayerResult r : resultados) {
            boolean califica = leaderboard.wouldQualify(r);
            leaderboard.addResult(r);
            System.out.printf("  Registrado: %-7s movs=%-3d empujes=%-2d  %s%n",
                    r.getPlayerName(), r.getMoveCount(), r.getPushCount(),
                    califica ? "[CALIFICA]" : "[no califica]");
        }

        System.out.println("\nLeaderboard final:");
        System.out.println(leaderboard);

        // ════════════════════════════════════════════════════════════════════
        //  RESUMEN DE COMPLEJIDAD
        // ════════════════════════════════════════════════════════════════════
        System.out.println("─── Resumen de complejidad ───");
        System.out.println("InputBuffer  enqueue/dequeue : O(1) amortizado");
        System.out.println("UndoStack    push/pop        : O(1) amortizado");
        System.out.println("TransTable   markVisited     : O(B) — B = #cajas");
        System.out.println("TransTable   isVisited       : O(B) promedio, O(1) con hash cacheado");
        System.out.println("Leaderboard  addResult       : O(log K) — K = tamaño ranking");
        System.out.println("Leaderboard  getTopK         : O(K log K)");
        System.out.println("Espacio total (n estados)    : O(n·B) UndoStack + O(n·B) TransTable + O(K) Leaderboard");
    }
}
