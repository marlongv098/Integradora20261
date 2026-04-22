package com.sokoban.model;

import java.time.Instant;
import java.util.Comparator;

/**
 * Resultado final de una partida completada en un nivel.
 * Clase inmutable usada por {@link com.sokoban.ds.Leaderboard}.
 *
 * <p>Métricas de clasificación (en orden de prioridad):
 * <ol>
 *   <li>Movimientos — criterio primario (menos = mejor)</li>
 *   <li>Empujes     — criterio secundario (menos = mejor)</li>
 *   <li>Tiempo      — criterio terciario (menos = mejor)</li>
 * </ol>
 *
 * <h3>Complejidad:</h3>
 * <ul>
 *   <li>Construcción: O(1)</li>
 *   <li>Comparación:  O(1)</li>
 * </ul>
 */
public final class PlayerResult {

    private final String  playerName;
    private final String  levelId;
    private final int     moveCount;
    private final int     pushCount;
    private final long    elapsedMillis;
    private final Instant timestamp;

    /** Ordena por movimientos ascendente (menos = mejor). */
    public static final Comparator<PlayerResult> BY_MOVES =
            Comparator.comparingInt(PlayerResult::getMoveCount);

    /** Ordena por empujes ascendente (menos = mejor). */
    public static final Comparator<PlayerResult> BY_PUSHES =
            Comparator.comparingInt(PlayerResult::getPushCount);

    /** Ordena por tiempo ascendente (menos = mejor). */
    public static final Comparator<PlayerResult> BY_TIME =
            Comparator.comparingLong(PlayerResult::getElapsedMillis);

    /** Comparador multi-criterio: movimientos → empujes → tiempo. */
    public static final Comparator<PlayerResult> COMBINED =
            BY_MOVES.thenComparing(BY_PUSHES).thenComparing(BY_TIME);

    public PlayerResult(String playerName, String levelId,
                        int moveCount, int pushCount, long elapsedMillis) {
        this.playerName    = playerName;
        this.levelId       = levelId;
        this.moveCount     = moveCount;
        this.pushCount     = pushCount;
        this.elapsedMillis = elapsedMillis;
        this.timestamp     = Instant.now();
    }

    /** Factory desde un GameState final. */
    public static PlayerResult fromState(String playerName, String levelId,
                                          GameState finalState) {
        return new PlayerResult(playerName, levelId,
                finalState.getMoveCount(),
                finalState.getPushCount(),
                finalState.getElapsedMillis());
    }

    public String  getPlayerName()    { return playerName;    }
    public String  getLevelId()       { return levelId;       }
    public int     getMoveCount()     { return moveCount;     }
    public int     getPushCount()     { return pushCount;     }
    public long    getElapsedMillis() { return elapsedMillis; }
    public Instant getTimestamp()     { return timestamp;     }

    @Override
    public String toString() {
        return String.format("PlayerResult{jugador='%s', nivel='%s', movs=%d, empujes=%d, t=%dms}",
                playerName, levelId, moveCount, pushCount, elapsedMillis);
    }
}
