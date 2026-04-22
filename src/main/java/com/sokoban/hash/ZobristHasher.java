package com.sokoban.hash;

import com.sokoban.model.GameState;
import com.sokoban.model.Position;

import java.util.Random;

/**
 * Hashing de Zobrist para estados del tablero Sokoban.
 *
 * <h2>Idea central</h2>
 * <p>Para cada celda (r, c) y cada tipo de entidad (jugador=0, caja=1),
 * se pre-genera un número aleatorio de 64 bits.
 * El hash de un estado = XOR de todos los valores de las entidades presentes.
 *
 * <h2>¿Por qué XOR?</h2>
 * <ul>
 *   <li>Es su propio inverso: A ^ A = 0 (quitar = añadir).</li>
 *   <li>Conmutativo: el orden de las cajas no afecta el hash.</li>
 *   <li>Un solo ciclo de CPU.</li>
 * </ul>
 *
 * <h2>Actualización incremental O(1)</h2>
 * <p>Cuando el jugador se mueve de A a B:
 * {@code newHash = oldHash ^ table[PLAYER][A] ^ table[PLAYER][B]}
 *
 * <h2>Complejidad</h2>
 * <ul>
 *   <li>Inicialización: O(R·C)</li>
 *   <li>hash(GameState): O(B)</li>
 *   <li>Actualización incremental: O(1)</li>
 *   <li>Espacio: O(R·C)</li>
 * </ul>
 */
public final class ZobristHasher {

    private static final int PLAYER   = 0;
    private static final int BOX      = 1;
    private static final int ENTITIES = 2;

    /** table[entidad][fila][columna] → valor aleatorio de 64 bits */
    private final long[][][] table;
    private final int rows;
    private final int cols;

    /**
     * @param rows filas del tablero
     * @param cols columnas del tablero
     * @param seed semilla (42L para reproducibilidad)
     */
    public ZobristHasher(int rows, int cols, long seed) {
        this.rows  = rows;
        this.cols  = cols;
        this.table = new long[ENTITIES][rows][cols];
        Random rng = new Random(seed);
        for (int e = 0; e < ENTITIES; e++)
            for (int r = 0; r < rows; r++)
                for (int c = 0; c < cols; c++)
                    table[e][r][c] = rng.nextLong();
    }

    public ZobristHasher(int rows, int cols) { this(rows, cols, 42L); }

    /**
     * Hash completo desde un GameState. Complejidad: O(B).
     */
    public long hash(GameState state) {
        long h = valueForPlayer(state.getPlayer());
        for (Position box : state.getBoxes()) h ^= valueForBox(box);
        return h;
    }

    /**
     * Actualización incremental al mover el jugador. Complejidad: O(1).
     */
    public long updatePlayerMove(long currentHash, Position from, Position to) {
        return currentHash ^ valueForPlayer(from) ^ valueForPlayer(to);
    }

    /**
     * Actualización incremental al mover una caja. Complejidad: O(1).
     */
    public long updateBoxMove(long currentHash,
                               Position boxFrom, Position boxTo,
                               Position playerFrom, Position playerTo) {
        return currentHash
                ^ valueForBox(boxFrom) ^ valueForBox(boxTo)
                ^ valueForPlayer(playerFrom) ^ valueForPlayer(playerTo);
    }

    public long valueForPlayer(Position p) { return tableAt(PLAYER, p); }
    public long valueForBox(Position p)    { return tableAt(BOX, p);    }

    private long tableAt(int entity, Position p) {
        if (p.row < 0 || p.row >= rows || p.col < 0 || p.col >= cols)
            throw new IllegalArgumentException(
                    "Posición fuera del tablero: " + p + " (" + rows + "x" + cols + ")");
        return table[entity][p.row][p.col];
    }

    public int getRows() { return rows; }
    public int getCols() { return cols; }
}
