package com.sokoban.model;

import java.time.Instant;
import java.util.Comparator;

/**
 * Representa el resultado final de una partida completada en un nivel.
 *
 * <p>Almacena las tres métricas de clasificación:
 * <ol>
 *   <li><strong>Movimientos</strong> — criterio primario (menos = mejor).</li>
 *   <li><strong>Empujes</strong> — criterio secundario (menos = mejor).</li>
 *   <li><strong>Tiempo</strong> — criterio terciario (menos = mejor).</li>
 * </ol>
 *
 * <p>Clase inmutable usada por {@link com.sokoban.ds.Leaderboard}.
 *
 * <h3>Comparadores predefinidos:</h3>
 * <pre>
 *   PlayerResult.BY_MOVES    — para top-K por movimientos
 *   PlayerResult.BY_PUSHES   — para top-K por empujes
 *   PlayerResult.BY_TIME     — para top-K por tiempo
 *   PlayerResult.COMBINED    — para top-K multi-criterio (moves → pushes → time)
 * </pre>
 *
 * <h3>Complejidad:</h3>
 * <ul>
 *   <li>Construcción:  O(1)</li>
 *   <li>Comparación:   O(1) — compara primitivos</li>
 * </ul>
 */
public final class PlayerResult {

    // ─────────────────────────────────────────
    //  Campos
    // ─────────────────────────────────────────

    /** Nombre o identificador del jugador. */
    private final String playerName;

    /** Identificador del nivel completado. */
    private final String levelId;

    /** Total de movimientos en la partida ganadora. */
    private final int moveCount;

    /** Total de empujes de cajas en la partida ganadora. */
    private final int pushCount;

    /** Tiempo total de la partida en milisegundos. */
    private final long elapsedMillis;

    /** Marca de tiempo en que se registró el resultado. */
    private final Instant timestamp;

    // ─────────────────────────────────────────
    //  Comparadores predefinidos (constantes públicas)
    // ─────────────────────────────────────────

    /**
     * Ordena resultados de mejor (menos movimientos) a peor.
     * Criterio único: movimientos.
     */
    public static final Comparator<PlayerResult> BY_MOVES =
            Comparator.comparingInt(PlayerResult::getMoveCount);

    /**
     * Ordena resultados por empujes de cajas (menos = mejor).
     */
    public static final Comparator<PlayerResult> BY_PUSHES =
            Comparator.comparingInt(PlayerResult::getPushCount);

    /**
     * Ordena resultados por tiempo transcurrido (menos = mejor).
     */
    public static final Comparator<PlayerResult> BY_TIME =
            Comparator.comparingLong(PlayerResult::getElapsedMillis);

    /**
     * Comparador multi-criterio: movimientos → empujes → tiempo.
     * Usado como comparador predeterminado en el Leaderboard principal.
     */
    public static final Comparator<PlayerResult> COMBINED =
            BY_MOVES.thenComparing(BY_PUSHES).thenComparing(BY_TIME);

    // ─────────────────────────────────────────
    //  Constructor
    // ─────────────────────────────────────────

    /**
     * Construye un resultado de partida.
     *
     * @param playerName    nombre del jugador (no nulo)
     * @param levelId       ID del nivel (no nulo)
     * @param moveCount     movimientos totales (≥ 0)
     * @param pushCount     empujes totales (≥ 0)
     * @param elapsedMillis tiempo en ms (≥ 0)
     */
    public PlayerResult(String playerName, String levelId,
                        int moveCount, int pushCount, long elapsedMillis) {
        this.playerName    = playerName;
        this.levelId       = levelId;
        this.moveCount     = moveCount;
        this.pushCount     = pushCount;
        this.elapsedMillis = elapsedMillis;
        this.timestamp     = Instant.now();
    }

    // ─────────────────────────────────────────
    //  Factory desde GameState
    // ─────────────────────────────────────────

    /**
     * Crea un {@code PlayerResult} directamente desde un {@link GameState} final.
     *
     * @param playerName nombre del jugador
     * @param levelId    ID del nivel
     * @param finalState estado al terminar el nivel
     * @return nuevo resultado registrado en el instante actual
     */
    public static PlayerResult fromState(String playerName, String levelId,
                                         GameState finalState) {
        return new PlayerResult(playerName, levelId,
                finalState.getMoveCount(),
                finalState.getPushCount(),
                finalState.getElapsedMillis());
    }

    // ─────────────────────────────────────────
    //  Getters
    // ─────────────────────────────────────────

    public String  getPlayerName()    { return playerName;    }
    public String  getLevelId()       { return levelId;       }
    public int     getMoveCount()     { return moveCount;     }
    public int     getPushCount()     { return pushCount;     }
    public long    getElapsedMillis() { return elapsedMillis; }
    public Instant getTimestamp()     { return timestamp;     }

    // ─────────────────────────────────────────
    //  toString
    // ─────────────────────────────────────────

    @Override
    public String toString() {
        return String.format("PlayerResult{jugador='%s', nivel='%s', movs=%d, empujes=%d, t=%dms}",
                playerName, levelId, moveCount, pushCount, elapsedMillis);
    }
}

