package com.sokoban.model;

/**
 * Coordenada 2D inmutable del tablero Sokoban (fila, columna).
 *
 * <p>Usada para representar la posición del jugador y de las cajas.
 * La inmutabilidad garantiza que los estados almacenados en la pila de undo
 * y en la tabla de transposición no sean modificados accidentalmente.
 *
 * <h3>Complejidad:</h3>
 * <ul>
 *   <li>Construcción:  O(1) tiempo, O(1) espacio</li>
 *   <li>equals():      O(1) tiempo</li>
 *   <li>hashCode():    O(1) tiempo  → clave eficiente para HashMap</li>
 *   <li>translate():   O(1) tiempo  → genera nueva posición sin mutación</li>
 * </ul>
 */
public final class Position implements Comparable<Position> {

    /** Índice de fila (eje Y del tablero). */
    public final int row;

    /** Índice de columna (eje X del tablero). */
    public final int col;

    /** Deltas de movimiento: [ARRIBA, ABAJO, IZQUIERDA, DERECHA] */
    public static final int[] DR = {-1,  1,  0,  0};
    public static final int[] DC = { 0,  0, -1,  1};

    /**
     * Construye una posición en la celda (row, col).
     *
     * @param row fila (≥ 0)
     * @param col columna (≥ 0)
     */
    public Position(int row, int col) {
        this.row = row;
        this.col = col;
    }

    /**
     * Retorna una nueva posición desplazada (dr, dc) celdas.
     * No modifica {@code this} — cumple principio de inmutabilidad.
     *
     * <p>Complejidad: O(1)
     *
     * @param dr desplazamiento de fila
     * @param dc desplazamiento de columna
     * @return nueva posición trasladada
     */
    public Position translate(int dr, int dc) {
        return new Position(row + dr, col + dc);
    }

    /**
     * Dos posiciones son iguales si y solo si tienen la misma fila y columna.
     * Requerido para usar {@code Position} como clave en {@link java.util.HashMap}.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Position)) return false;
        Position p = (Position) o;
        return row == p.row && col == p.col;
    }

    /**
     * Codifica (row, col) en un entero único mediante función polinomial.
     * Evita colisiones para tableros de hasta ~10 000 columnas.
     *
     * <p>Complejidad: O(1)
     */
    @Override
    public int hashCode() {
        return 31 * row + col;
    }

    /**
     * Orden canónico: primero por fila, luego por columna.
     * Necesario para el {@link java.util.TreeSet} dentro de {@link GameState}.
     */
    @Override
    public int compareTo(Position other) {
        if (this.row != other.row) return Integer.compare(this.row, other.row);
        return Integer.compare(this.col, other.col);
    }

    @Override
    public String toString() {
        return "(" + row + "," + col + ")";
    }
}

