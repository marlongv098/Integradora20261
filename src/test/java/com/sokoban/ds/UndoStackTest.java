package com.sokoban.ds;

import com.sokoban.model.GameState;
import com.sokoban.model.Position;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.EmptyStackException;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class UndoStackTest {

    private UndoStack stack;
    private GameState stateA, stateB;

    @BeforeEach
    void setUp() {
        stack  = new UndoStack();
        stateA = GameState.initial(new Position(1, 1), Set.of(new Position(2, 2)));
        stateB = GameState.initial(new Position(1, 2), Set.of(new Position(2, 2)));
    }

    @Test
    void push_undo_restauraEstadoAnterior() {
        stack.push(stateA);
        assertEquals(stateA, stack.undo());
    }

    @Test
    void lifo_ordenCorrecto() {
        stack.push(stateA);
        stack.push(stateB);
        assertEquals(stateB, stack.undo());
        assertEquals(stateA, stack.undo());
    }

    @Test
    void undo_stackVacio_lanzaExcepcion() {
        assertThrows(EmptyStackException.class, () -> stack.undo());
    }

    @Test
    void tryUndo_stackVacio_retornaEmpty() {
        assertTrue(stack.tryUndo().isEmpty());
    }

    @Test
    void canUndo_reflejaEstadoCorrectamente() {
        assertFalse(stack.canUndo());
        stack.push(stateA);
        assertTrue(stack.canUndo());
        stack.undo();
        assertFalse(stack.canUndo());
    }

    @Test
    void maxDepth_descartaEstadoMasAntiguo() {
        UndoStack limitada = new UndoStack(2);
        GameState s1 = GameState.initial(new Position(0, 0), Set.of());
        GameState s2 = GameState.initial(new Position(0, 1), Set.of());
        GameState s3 = GameState.initial(new Position(0, 2), Set.of());
        limitada.push(s1);
        limitada.push(s2);
        limitada.push(s3); // s1 debe ser descartado
        assertEquals(2, limitada.size());
        assertEquals(s3, limitada.undo());
        assertEquals(s2, limitada.undo());
    }

    @Test
    void clear_vaciaPila() {
        stack.push(stateA);
        stack.push(stateB);
        stack.clear();
        assertTrue(stack.isEmpty());
        assertEquals(0, stack.size());
    }
}
