package com.sokoban.model;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

/**
 * Instantánea <strong>inmutable</strong> del estado del tablero Sokoban.
 *
 * <p>El estado lógico está definido por:
 * <ul>
 *   <li>Posición del jugador.</li>
 *   <li>Conjunto canónico (ordenado) de posiciones de cajas.</li>
 * </ul>
 *
 * <p>Las estadísticas (movimientos, empujes, tiempo) <em>no</em> forman parte
 * de la identidad lógica del estado: dos instancias con igual jugador + cajas
 * son {@code equals} aunque difieran en estadísticas. Esto es correcto para
 * la tabla de transposición (detección de ciclos), donde solo interesa
 * si la posición ya fue visitada.
 *
 * <h3>Por qué inmutable:</h3>
 * <ul>
 *   <li>La {@link com.sokoban.ds.UndoStack} necesita guardar referencias
 *       seguras sin copias defensivas adicionales.</li>
 *   <li>La {@link com.sokoban.ds.TranspositionTable} necesita claves
 *       cuyo hash no cambie después de ser insertadas.</li>
 * </ul>
 *
 * <h3>Complejidad:</h3>
 * <ul>
 *   <li>Construcción:   O(B log B) — ordenar B cajas en TreeSet</li>
 *   <li>equals():       O(B) — comparar conjuntos de cajas</li>
 *   <li>hashCode():     O(B) primera llamada; O(1) llamadas posteriores (caché)</li>
 *   <li>withPlayer():   O(B log B) — crea nuevo estado conservando cajas</li>
 *   <li>withBoxMoved(): O(B log B) — crea nuevo estado moviendo una caja</li>
 * </ul>
 * donde B = número de cajas en el nivel.
 */
public final class GameState {

    private final Position player;
    private final Set<Position> boxes;
    private final int moveCount;
    private final int pushCount;
    private final long elapsedMillis;
    private int cachedHash;
    private boolean hashComputed;

    public GameState(Position player, Set<Position> boxes,
                     int moveCount, int pushCount, long elapsedMillis) {
        if (player == null) throw new IllegalArgumentException("player no puede ser null");
        if (boxes  == null) throw new IllegalArgumentException("boxes no puede ser null");
        this.player        = player;
        this.moveCount     = moveCount;
        this.pushCount     = pushCount;
        this.elapsedMillis = elapsedMillis;
        this.hashComputed  = false;
        TreeSet<Position> sorted = new TreeSet<>(boxes);
        this.boxes = Collections.unmodifiableSet(sorted);
    }

    public static GameState initial(Position player, Set<Position> boxes) {
        return new GameState(player, boxes, 0, 0, 0L);
    }

    /**
     * Retorna un nuevo estado con el jugador en {@code newPlayer}.
     * Complejidad: O(B log B)
     */
    public GameState withPlayer(Position newPlayer, long movedTime) {
        return new GameState(newPlayer, boxes,
                             moveCount + 1, pushCount, elapsedMillis + movedTime);
    }

    /**
     * Retorna un nuevo estado con la caja en {@code from} movida a {@code to}.
     * Complejidad: O(B log B)
     */
    public GameState withBoxMoved(Position from, Position to,
                                  Position newPlayer, long movedTime) {
        if (!boxes.contains(from)) {
            throw new IllegalArgumentException("No hay caja en " + from);
        }
        Set<Position> newBoxes = new HashSet<>(boxes);
        newBoxes.remove(from);
        newBoxes.add(to);
        return new GameState(newPlayer, newBoxes,
                             moveCount + 1, pushCount + 1, elapsedMillis + movedTime);
    }

    public Position      getPlayer()       { return player;        }
    public Set<Position> getBoxes()        { return boxes;         }
    public int           getMoveCount()    { return moveCount;     }
    public int           getPushCount()    { return pushCount;     }
    public long          getElapsedMillis(){ return elapsedMillis; }
    public boolean       hasBoxAt(Position p){ return boxes.contains(p); }

    /**
     * Identidad lógica basada en jugador + cajas (NO en estadísticas).
     * Complejidad: O(B)
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof GameState)) return false;
        GameState other = (GameState) o;
        return player.equals(other.player) && boxes.equals(other.boxes);
    }

    /**
     * Hash cacheado. O(B) primera vez; O(1) posteriores.
     */
    @Override
    public int hashCode() {
        if (!hashComputed) {
            cachedHash = 31 * player.hashCode() + boxes.hashCode();
            hashComputed = true;
        }
        return cachedHash;
    }

    @Override
    public String toString() {
        return String.format("GameState{player=%s, cajas=%d, movs=%d, empujes=%d, t=%dms}",
                player, boxes.size(), moveCount, pushCount, elapsedMillis);
    }
}
