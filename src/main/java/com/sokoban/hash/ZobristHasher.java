package com.sokoban.hash;

import com.sokoban.model.GameState;
import com.sokoban.model.Position;

import java.util.Random;

/**
 * Implementa el <strong>Hashing de Zobrist</strong> para estados del tablero Sokoban.
 *
 * <h2>¿Qué es Zobrist Hashing?</h2>
 * <p>Técnica inventada por Albert Zobrist (1970) para computar hashes de posiciones
 * en juegos de tablero de forma eficiente e incremental.
 *
 * <h2>Idea central:</h2>
 * <ol>
 *   <li>En la inicialización: para cada celda (r, c) y cada tipo de entidad
 *       (jugador, caja), se genera un número aleatorio de 64 bits.</li>
 *   <li>El hash de un estado = XOR de los valores aleatorios de todas
 *       las entidades presentes en el tablero.</li>
 *   <li>Ventaja: si el jugador se mueve de (r1,c1) a (r2,c2), el nuevo hash
 *       se obtiene en O(1): {@code hash ^= table[PLAYER][r1][c1] ^ table[PLAYER][r2][c2]}.</li>
 * </ol>
 *
 * <h2>¿Por qué XOR?</h2>
 * <ul>
 *   <li>XOR es su propio inverso: A ^ A = 0 (quitar una entidad es igual que añadirla).</li>
 *   <li>Conmutativo y asociativo: el orden de las cajas no importa → mismo hash.</li>
 *   <li>Operación de un solo ciclo de CPU.</li>
 * </ul>
 *
 * <h2>Colisiones:</h2>
 * <p>Con 64 bits aleatorios, la probabilidad de colisión entre dos estados distintos
 * es ≈ 1/2^64 ≈ 5.4 × 10^-20. En la práctica se verifica con {@code equals()} al
 * recuperar de la tabla de transposición.
 *
 * <h2>Complejidad:</h2>
 * <ul>
 *   <li>Inicialización: O(R × C × 2) = O(R·C) — R filas, C columnas</li>
 *   <li>hash(GameState): O(B) — suma XOR sobre B cajas + 1 jugador</li>
 *   <li>Actualización incremental (moverJugador): O(1)</li>
 *   <li>Actualización incremental (moverCaja):    O(1)</li>
 *   <li>Espacio: O(R × C × 2) para la tabla de valores aleatorios</li>
 * </ul>
 */
public final class ZobristHasher {

    // Índices de entidad en la tabla
    private static final int PLAYER = 0;
    private static final int BOX    = 1;
    private static final int ENTITIES = 2;

    /** Tabla de valores aleatorios: table[entidad][fila][columna] */
    private final long[][][] table;

    private final int rows;
    private final int cols;

    /**
     * Construye un hasher para un tablero de {@code rows} filas × {@code cols} columnas.
     * Genera la tabla de valores Zobrist con semilla fija para reproducibilidad.
     *
     * <p>Complejidad: O(R × C × 2) tiempo y espacio.
     *
     * @param rows   número de filas del tablero (> 0)
     * @param cols   número de columnas del tablero (> 0)
     * @param seed   semilla para el generador aleatorio (usa 42L para reproducibilidad)
     */
    public ZobristHasher(int rows, int cols, long seed) {
        this.rows  = rows;
        this.cols  = cols;
        this.table = new long[ENTITIES][rows][cols];

        Random rng = new Random(seed);
        for (int entity = 0; entity < ENTITIES; entity++) {
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    table[entity][r][c] = rng.nextLong();
                }
            }
        }
    }

    /**
     * Constructor con semilla por defecto (42L).
     *
     * @param rows filas del tablero
     * @param cols columnas del tablero
     */
    public ZobristHasher(int rows, int cols) {
        this(rows, cols, 42L);
    }

    // ─────────────────────────────────────────────────────
    //  Hash completo desde un GameState
    // ─────────────────────────────────────────────────────

    /**
     * Calcula el hash Zobrist de 64 bits para el estado dado.
     *
     * <p>hash = zobristPlayer(state.player)
     *         XOR zobristBox(box₁)
     *         XOR zobristBox(box₂) ... XOR zobristBox(boxₙ)
     *
     * <p>Complejidad: O(B) donde B = número de cajas.
     *
     * @param state estado del tablero a hashear
     * @return hash de 64 bits
     */
    public long hash(GameState state) {
        long h = valueForPlayer(state.getPlayer());
        for (Position box : state.getBoxes()) {
            h ^= valueForBox(box);
        }
        return h;
    }

    // ─────────────────────────────────────────────────────
    //  Actualización incremental (para motores de juego)
    // ─────────────────────────────────────────────────────

    /**
     * Actualiza el hash cuando el jugador se mueve de {@code from} a {@code to}.
     * No recomputa todo — aplica XOR de los dos valores afectados.
     *
     * <p>Complejidad: O(1)
     *
     * @param currentHash hash del estado anterior
     * @param from        posición anterior del jugador
     * @param to          nueva posición del jugador
     * @return nuevo hash del estado actualizado
     */
    public long updatePlayerMove(long currentHash, Position from, Position to) {
        return currentHash ^ valueForPlayer(from) ^ valueForPlayer(to);
    }

    /**
     * Actualiza el hash cuando una caja se mueve de {@code from} a {@code to}.
     * También actualiza el jugador (que ocupa la posición de la caja).
     *
     * <p>Complejidad: O(1)
     *
     * @param currentHash hash del estado anterior
     * @param boxFrom     posición anterior de la caja
     * @param boxTo       nueva posición de la caja
     * @param playerFrom  posición anterior del jugador
     * @param playerTo    nueva posición del jugador (= boxFrom)
     * @return nuevo hash del estado actualizado
     */
    public long updateBoxMove(long currentHash,
                              Position boxFrom,    Position boxTo,
                              Position playerFrom, Position playerTo) {
        return currentHash
                ^ valueForBox(boxFrom)    // quitar caja de origen
                ^ valueForBox(boxTo)      // poner caja en destino
                ^ valueForPlayer(playerFrom)  // quitar jugador de origen
                ^ valueForPlayer(playerTo);   // poner jugador en destino
    }

    // ─────────────────────────────────────────────────────
    //  Helpers de acceso a la tabla
    // ─────────────────────────────────────────────────────

    /**
     * Retorna el valor Zobrist para el jugador en posición {@code p}.
     * Clampea posiciones fuera de rango para evitar ArrayIndexOutOfBounds.
     */
    public long valueForPlayer(Position p) {
        return tableAt(PLAYER, p);
    }

    /**
     * Retorna el valor Zobrist para una caja en posición {@code p}.
     */
    public long valueForBox(Position p) {
        return tableAt(BOX, p);
    }

    /**
     * Acceso seguro a la tabla: verifica bounds antes de acceder.
     *
     * @throws IllegalArgumentException si la posición está fuera del tablero
     */
    private long tableAt(int entity, Position p) {
        if (p.row < 0 || p.row >= rows || p.col < 0 || p.col >= cols) {
            throw new IllegalArgumentException(
                    "Posición fuera del tablero: " + p + " (tablero " + rows + "x" + cols + ")");
        }
        return table[entity][p.row][p.col];
    }

    /** @return número de filas configurado */
    public int getRows() { return rows; }

    /** @return número de columnas configurado */
    public int getCols() { return cols; }
}
