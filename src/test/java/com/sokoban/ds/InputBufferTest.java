package com.sokoban.ds;

import com.sokoban.model.Command;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import static org.junit.jupiter.api.Assertions.*;

class InputBufferTest {

    private InputBuffer buffer;

    @BeforeEach
    void setUp() {
        buffer = new InputBuffer();
    }

    @Test
    void enqueue_dequeue_fifoOrden() {
        buffer.enqueue(Command.MOVE_UP);
        buffer.enqueue(Command.MOVE_RIGHT);
        buffer.enqueue(Command.MOVE_DOWN);
        assertEquals(Command.MOVE_UP,    buffer.dequeue());
        assertEquals(Command.MOVE_RIGHT, buffer.dequeue());
        assertEquals(Command.MOVE_DOWN,  buffer.dequeue());
    }

    @Test
    void dequeue_vacio_lanzaExcepcion() {
        assertThrows(NoSuchElementException.class, () -> buffer.dequeue());
    }

    @Test
    void tryDequeue_vacio_retornaEmpty() {
        assertTrue(buffer.tryDequeue().isEmpty());
    }

    @Test
    void capacidadAcotada_descartaNuevos() {
        InputBuffer acotado = new InputBuffer(2);
        assertTrue(acotado.enqueue(Command.MOVE_UP));
        assertTrue(acotado.enqueue(Command.MOVE_DOWN));
        assertFalse(acotado.enqueue(Command.MOVE_LEFT)); // descartado
        assertEquals(2, acotado.size());
        assertEquals(1, acotado.getTotalDropped());
    }

    @Test
    void dropRate_calculoCorrect() {
        InputBuffer acotado = new InputBuffer(1);
        acotado.enqueue(Command.MOVE_UP);
        acotado.enqueue(Command.MOVE_DOWN); // descartado
        assertEquals(0.5, acotado.getDropRate(), 0.001);
    }

    @Test
    void drainAll_procesaEnOrdenYVacia() {
        buffer.enqueue(Command.MOVE_UP);
        buffer.enqueue(Command.MOVE_LEFT);
        List<Command> procesados = new ArrayList<>();
        buffer.drainAll(procesados::add);
        assertEquals(List.of(Command.MOVE_UP, Command.MOVE_LEFT), procesados);
        assertTrue(buffer.isEmpty());
    }

    @Test
    void peek_noExtrae() {
        buffer.enqueue(Command.UNDO);
        assertEquals(Command.UNDO, buffer.peek());
        assertEquals(1, buffer.size());
    }

    @Test
    void clear_vaciaCola() {
        buffer.enqueue(Command.MOVE_UP);
        buffer.enqueue(Command.RESET);
        buffer.clear();
        assertTrue(buffer.isEmpty());
    }
}
