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

    // ──────────────────────────────────────────────
    //  Campos de estado lógico (parte de la identidad)
    // ──────────────────────────────────────────────

    /** Posición actual del jugador. */
    private final Position player;

    /**
     * Conjunto de posiciones de cajas, ordenado canónicamente (fila, col).
     * La canonicalización garantiza que dos estados con las mismas cajas
     * en distinto orden de inserción sean {@code equals}.
     */
    private final Set<Position> boxes;

    // ──────────────────────────────────────────────
    //  Estadísticas (NO forman parte de la identidad)
    // ──────────────────────────────────────────────

    /** Total de movimientos realizados hasta este estado. */
    private final int moveCount;

    /** Total de empujes de cajas hasta este estado. */
    private final int pushCount;

    /** Tiempo acumulado en milisegundos hasta este estado. */
    private final long elapsedMillis;

    // ──────────────────────────────────────────────
    //  Cache del hashCode
    // ──────────────────────────────────────────────

    /**
     * Hash code cacheado. Se calcula en la primera llamada a {@link #hashCode()}
     * y se reutiliza en todas las siguientes. Seguro en un objeto inmutable
     * sin necesidad de sincronización (worst case: se calcula dos veces en
     * concurrencia, ambas con el mismo resultado).
     */
    private int cachedHash;
    private boolean hashComputed;

    // ──────────────────────────────────────────────
    //  Constructor principal
    // ──────────────────────────────────────────────

    /**
     * Construye un nuevo estado inmutable.
     *
     * @param player       posición del jugador (no nulo)
     * @param boxes        posiciones de cajas (se copia internamente; no nulo)
     * @param moveCount    movimientos acumulados (≥ 0)
     * @param pushCount    empujes acumulados (≥ 0)
     * @param elapsedMillis tiempo transcurrido en ms (≥ 0)
     */
    public GameState(Position player, Set<Position> boxes,
                     int moveCount, int pushCount, long elapsedMillis) {
        if (player == null) throw new IllegalArgumentException("player no puede ser null");
        if (boxes  == null) throw new IllegalArgumentException("boxes no puede ser null");

        this.player        = player;
        this.moveCount     = moveCount;
        this.pushCount     = pushCount;
        this.elapsedMillis = elapsedMillis;
        this.hashComputed  = false;

        // Copia defensiva y canonicalización (orden fila-columna)
        TreeSet<Position> sorted = new TreeSet<>(boxes);
        this.boxes = Collections.unmodifiableSet(sorted);
    }

    // ──────────────────────────────────────────────
    //  Constructores de conveniencia (factory methods)
    // ──────────────────────────────────────────────

    /**
     * Estado inicial de un nivel (0 movimientos, 0 empujes, tiempo 0).
     *
     * @param player posición inicial del jugador
     * @param boxes  posiciones iniciales de las cajas
     * @return nuevo GameState en t=0
     */
    public static GameState initial(Position player, Set<Position> boxes) {
        return new GameState(player, boxes, 0, 0, 0L);
    }

    // ──────────────────────────────────────────────
    //  Métodos de transición (retornan NUEVO estado)
    // ──────────────────────────────────────────────

    /**
     * Retorna un nuevo estado con el jugador en {@code newPlayer}.
     * Las cajas y estadísticas son copiadas del estado actual.
     *
     * <p>Complejidad: O(B log B)
     *
     * @param newPlayer nueva posición del jugador
     * @param movedTime tiempo adicional transcurrido en ms
     * @return nuevo GameState
     */
    public GameState withPlayer(Position newPlayer, long movedTime) {
        return new GameState(newPlayer, boxes,
                moveCount + 1, pushCount, elapsedMillis + movedTime);
    }

    /**
     * Retorna un nuevo estado con la caja en {@code from} movida a {@code to}.
     * Incrementa el contador de empujes y de movimientos.
     *
     * <p>Complejidad: O(B log B)
     *
     * @param from       posición actual de la caja
     * @param to         nueva posición de la caja
     * @param movedTime  tiempo adicional transcurrido en ms
     * @return nuevo GameState
     * @throws IllegalArgumentException si no hay caja en {@code from}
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

    // ──────────────────────────────────────────────
    //  Getters
    // ──────────────────────────────────────────────

    /** @return posición del jugador en este estado */
    public Position getPlayer() { return player; }

    /** @return vista no modificable del conjunto de cajas */
    public Set<Position> getBoxes() { return boxes; }

    /** @return número de movimientos realizados hasta este estado */
    public int getMoveCount() { return moveCount; }

    /** @return número de empujes de cajas hasta este estado */
    public int getPushCount() { return pushCount; }

    /** @return tiempo acumulado en milisegundos */
    public long getElapsedMillis() { return elapsedMillis; }

    /** @return true si la caja está en la posición dada */
    public boolean hasBoxAt(Position p) { return boxes.contains(p); }

    // ──────────────────────────────────────────────
    //  Identidad lógica (equals / hashCode)
    // ──────────────────────────────────────────────

    /**
     * Dos estados son iguales si y solo si el jugador y las cajas
     * están en las mismas posiciones. Las estadísticas NO se consideran.
     *
     * <p>Complejidad: O(B)
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof GameState)) return false;
        GameState other = (GameState) o;
        return player.equals(other.player) && boxes.equals(other.boxes);
    }

    /**
     * Hash basado en jugador y cajas (no en estadísticas).
     * Usa caché para evitar recomputar O(B) en cada lookup de HashMap.
     *
     * <p>Consistente con {@link #equals}: si a.equals(b) → a.hashCode() == b.hashCode()
     *
     * <p>Complejidad: O(B) primera vez; O(1) posteriormente.
     */
    @Override
    public int hashCode() {
        if (!hashComputed) {
            // Multiplicación por primo para mezclar bits y reducir colisiones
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

