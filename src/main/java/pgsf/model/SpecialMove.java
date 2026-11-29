package pgsf.model;

import java.util.function.Function;

/*
 * Definizione di una mossa speciale: sequenza di direzioni + tasto.
 * Ogni personaggio registra le sue in Player.specialMoves (vedi paolo.java).
 * L'ordine di registrazione è la priorità: la prima che combacia vince.
 */
public class SpecialMove {

    public enum Button { PUNCH, KICK }

    public final String name;
    public final int[] motion;          // es. MotionBuffer.QUARTER_CIRCLE_FORWARD
    public final Button button;
    public final long inputWindowMs;    // tempo massimo per eseguire la sequenza
    public final SoundEvent sound;      // suono all'avvio (può essere null)
    private final Function<Player, Move> factory;

    public SpecialMove(String name, int[] motion, Button button, long inputWindowMs,
                       SoundEvent sound, Function<Player, Move> factory) {
        this.name = name;
        this.motion = motion;
        this.button = button;
        this.inputWindowMs = inputWindowMs;
        this.sound = sound;
        this.factory = factory;
    }

    public Move create(Player user) { return factory.apply(user); }
}
