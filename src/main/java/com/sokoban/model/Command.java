package com.sokoban.model;

/**
 * Representa todas las acciones posibles del jugador en Sokoban.
 *
 * <p>Estas constantes son los elementos almacenados en el {@link com.sokoban.ds.InputBuffer}.
 * Separar comandos de lógica de juego sigue el patrón <em>Command Pattern</em>,
 * facilitando futuros replays, gravación de partidas y análisis automático de soluciones.
 *
 * <h3>Complejidad del enum:</h3>
 * <ul>
 *   <li>Acceso a constante: O(1)</li>
 *   <li>Comparación (==):   O(1)</li>
 *   <li>values():           O(n) donde n = 6 (constante)</li>
 * </ul>
 */
public enum Command {

    /** Mover jugador una celda hacia arriba (fila - 1). */
    MOVE_UP,

    /** Mover jugador una celda hacia abajo (fila + 1). */
    MOVE_DOWN,

    /** Mover jugador una celda hacia la izquierda (columna - 1). */
    MOVE_LEFT,

    /** Mover jugador una celda hacia la derecha (columna + 1). */
    MOVE_RIGHT,

    /** Deshacer el último movimiento (consume un estado de la UndoStack). */
    UNDO,

    /** Reiniciar el nivel al estado inicial. */
    RESET;

    /**
     * Retorna {@code true} si este comando corresponde a un movimiento
     * direccional (no a UNDO ni RESET).
     *
     * @return true para MOVE_UP, MOVE_DOWN, MOVE_LEFT, MOVE_RIGHT
     */
    public boolean isMovement() {
        return this == MOVE_UP || this == MOVE_DOWN
                || this == MOVE_LEFT || this == MOVE_RIGHT;
    }

    /**
     * Convierte el comando de movimiento a deltas (dr, dc).
     *
     * @return array int[]{dr, dc} o int[]{0,0} si no es movimiento
     */
    public int[] toDelta() {
        switch (this) {
            case MOVE_UP:    return new int[]{-1,  0};
            case MOVE_DOWN:  return new int[]{ 1,  0};
            case MOVE_LEFT:  return new int[]{ 0, -1};
            case MOVE_RIGHT: return new int[]{ 0,  1};
            default:         return new int[]{ 0,  0};
        }
    }
}
