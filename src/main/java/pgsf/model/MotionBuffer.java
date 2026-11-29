package pgsf.model;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;

/*
 * Memorizza la storia recente delle direzioni della levetta per riconoscere
 * le mosse speciali (es. giù, giù-avanti, avanti + pugno).
 *
 * Le direzioni usano la "notazione numpad", RELATIVA al lato verso cui guarda il player:
 *   7 8 9      7 = su-indietro   8 = su     9 = su-avanti
 *   4 5 6      4 = indietro      5 = neutro 6 = avanti
 *   1 2 3      1 = giù-indietro  2 = giù    3 = giù-avanti
 */
public class MotionBuffer {

    // Sequenze già pronte
    public static final int[] QUARTER_CIRCLE_FORWARD = {2, 3, 6};
    public static final int[] QUARTER_CIRCLE_BACK    = {2, 1, 4};
    public static final int[] FORWARD_DOWN_FORWARD   = {6, 2, 3};

    private static final double STICK_THRESHOLD = 0.5;
    private static final long HISTORY_NS = 600_000_000L; // Si tiene solo l'ultimo 0.6 s

    private static class Entry {
        final int dir;
        final long timeNs;
        Entry(int dir, long timeNs) { this.dir = dir; this.timeNs = timeNs; }
    }

    private final Deque<Entry> history = new ArrayDeque<>();

    // Da chiamare a ogni tick con lo stato della levetta.
    // Convenzione del gioco: stickY > 0 = giù (come per il crouch in GameModel)
    public void record(double stickX, double stickY, boolean facingRight) {
        int x = stickX > STICK_THRESHOLD ? 1 : (stickX < -STICK_THRESHOLD ? -1 : 0);
        int y = stickY > STICK_THRESHOLD ? -1 : (stickY < -STICK_THRESHOLD ? 1 : 0);
        if (!facingRight) x = -x; // "avanti" è sempre verso dove guarda il player

        int dir = 5 + x + 3 * y;
        long now = System.nanoTime();

        // Si registra solo quando la direzione cambia
        if (history.isEmpty() || history.peekLast().dir != dir) {
            history.addLast(new Entry(dir, now));
        }
        while (!history.isEmpty() && now - history.peekFirst().timeNs > HISTORY_NS) {
            history.removeFirst();
        }
    }

    // True se la sequenza è stata eseguita (in ordine) negli ultimi windowMs millisecondi.
    // Fra un passo e l'altro sono tollerate direzioni intermedie.
    public boolean matches(int[] sequence, long windowMs) {
        long limit = System.nanoTime() - windowMs * 1_000_000L;
        int idx = sequence.length - 1;

        Iterator<Entry> it = history.descendingIterator();
        while (it.hasNext() && idx >= 0) {
            Entry e = it.next();
            if (e.timeNs < limit) break;
            if (e.dir == sequence[idx]) idx--;
        }
        return idx < 0;
    }

    // Svuota il buffer dopo una speciale riuscita, per non ripeterla per errore
    public void clear() { history.clear(); }
}
