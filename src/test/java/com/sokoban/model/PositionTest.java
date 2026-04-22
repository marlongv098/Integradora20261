package com.sokoban.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PositionTest {

    @Test
    void equals_mismaFila_mismaColumna_sonIguales() {
        assertEquals(new Position(2, 3), new Position(2, 3));
    }

    @Test
    void equals_distintas_noSonIguales() {
        assertNotEquals(new Position(2, 3), new Position(3, 2));
    }

    @Test
    void hashCode_consistenteConEquals() {
        Position a = new Position(4, 5);
        Position b = new Position(4, 5);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void translate_retornaNewPosition_noMutaOriginal() {
        Position original = new Position(3, 3);
        Position moved    = original.translate(-1, 0);
        assertEquals(new Position(2, 3), moved);
        assertEquals(new Position(3, 3), original); // inmutabilidad
    }

    @Test
    void compareTo_ordenFila_luegColumna() {
        assertTrue(new Position(1, 5).compareTo(new Position(2, 0)) < 0);
        assertTrue(new Position(2, 3).compareTo(new Position(2, 4)) < 0);
        assertEquals(0, new Position(3, 3).compareTo(new Position(3, 3)));
    }
}
