package com.sokoban.model;

import org.junit.jupiter.api.Test;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class GameStateTest {

    private static final Position PLAYER = new Position(2, 2);
    private static final Set<Position> BOXES = Set.of(
            new Position(3, 4), new Position(5, 1));

    @Test
    void initial_tieneCeroMovimientos() {
        GameState s = GameState.initial(PLAYER, BOXES);
        assertEquals(0, s.getMoveCount());
        assertEquals(0, s.getPushCount());
        assertEquals(0L, s.getElapsedMillis());
    }

    @Test
    void equals_mismaLogica_iguales_aunConDistintasStats() {
        GameState s1 = new GameState(PLAYER, BOXES, 5,  2, 10_000L);
        GameState s2 = new GameState(PLAYER, BOXES, 99, 9, 99_000L);
        assertEquals(s1, s2); // las estadísticas NO forman parte de la identidad
    }

    @Test
    void equals_distintoJugador_noIguales() {
        GameState s1 = GameState.initial(new Position(2, 2), BOXES);
        GameState s2 = GameState.initial(new Position(2, 3), BOXES);
        assertNotEquals(s1, s2);
    }

    @Test
    void hashCode_consistenteConEquals() {
        GameState s1 = new GameState(PLAYER, BOXES, 0, 0, 0L);
        GameState s2 = new GameState(PLAYER, BOXES, 5, 3, 1000L);
        assertEquals(s1.hashCode(), s2.hashCode());
    }

    @Test
    void withPlayer_creaNewState_noMutaOriginal() {
        GameState original = GameState.initial(PLAYER, BOXES);
        Position  newPos   = new Position(2, 3);
        GameState moved    = original.withPlayer(newPos, 100L);
        assertEquals(newPos, moved.getPlayer());
        assertEquals(PLAYER, original.getPlayer()); // inmutabilidad
        assertEquals(1, moved.getMoveCount());
    }

    @Test
    void withBoxMoved_incrementaPushCount() {
        GameState s      = GameState.initial(PLAYER, BOXES);
        Position  boxPos = new Position(3, 4);
        Position  newBox = new Position(3, 5);
        GameState pushed = s.withBoxMoved(boxPos, newBox, new Position(3, 4), 50L);
        assertEquals(1, pushed.getPushCount());
        assertTrue(pushed.hasBoxAt(newBox));
        assertFalse(pushed.hasBoxAt(boxPos));
    }
}
