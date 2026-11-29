package pgsf.controller;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.studiohartman.jamepad.ControllerManager;
import com.studiohartman.jamepad.ControllerState;

import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Window;
import pgsf.model.IReadOnlyInput;

/**
 * Gestisce l'input dei giocatori: controller (Jamepad/SDL2) e tastiera.
 *
 * Ogni giocatore puo' essere assegnato a un controller (indice >= 0)
 * oppure a uno dei due layout tastiera (KEYBOARD_1 / KEYBOARD_2).
 *
 * TASTIERA - Layout 1 (Giocatore che preme SPAZIO/INVIO):
 *   Movimento: W A S D   | Salto/Conferma: SPAZIO o INVIO
 *   Pugno: J  | Calcio: K | Difesa/Indietro: L
 *   Gancio: U | Hadouken: I | L1/R1: Q / E | Pausa: ESC
 *
 * TASTIERA - Layout 2 (Giocatore che preme NUMPAD 0 o 0):
 *   Movimento: FRECCE     | Salto/Conferma: NUMPAD 0 o 0 (anche 1-9 della riga numeri)
 *   Pugno: NUMPAD 1 | Calcio: NUMPAD 2 | Difesa/Indietro: NUMPAD 3
 *   Gancio: NUMPAD 4 | Hadouken: NUMPAD 5 | L1/R1: NUMPAD 7 / NUMPAD 9 | Pausa: BACKSPACE
 */
public class InputManager implements IReadOnlyInput {
    private static InputManager instance;
    private ControllerManager controllerManager;

    // Indici "virtuali" per i layout tastiera
    private static final int UNASSIGNED = -1;
    private static final int KEYBOARD_1 = -2;
    private static final int KEYBOARD_2 = -3;

    // Indici assegnati ai giocatori (-1 = non assegnato, >=0 pad, -2/-3 tastiera)
    private int p1Index = UNASSIGNED;
    private int p2Index = UNASSIGNED;

    // Tasti attualmente premuti
    private final Set<KeyCode> pressedKeys = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private final Set<Window> attachedWindows = Collections.newSetFromMap(new ConcurrentHashMap<>());

    // Costruttore privato per il Singleton
    private InputManager() {
        controllerManager = new ControllerManager();
        controllerManager.initSDLGamepad();
        System.out.println("Jamepad (SDL2) inizializzato. Premere un tasto sul pad o SPAZIO/INVIO (tastiera) per unirsi.");
    }

    public static InputManager getInstance() {
        if (instance == null) {
            instance = new InputManager();
        }
        return instance;
    }

    // --- TASTIERA ---
    /** Collega l'ascolto della tastiera alla finestra (vale per tutte le scene mostrate). */
    public void attachKeyboard(Window window) {
        if (window == null || !attachedWindows.add(window)) return;
        window.addEventFilter(KeyEvent.KEY_PRESSED, e -> pressedKeys.add(e.getCode()));
        window.addEventFilter(KeyEvent.KEY_RELEASED, e -> pressedKeys.remove(e.getCode()));
        // Se la finestra perde il focus i KEY_RELEASED non arrivano: azzeriamo
        window.focusedProperty().addListener((obs, was, now) -> {
            if (!now) pressedKeys.clear();
        });
    }

    private boolean key(KeyCode... codes) {
        for (KeyCode c : codes) {
            if (pressedKeys.contains(c)) return true;
        }
        return false;
    }

    private boolean kbJoin(int layout) {
        return layout == KEYBOARD_1
                ? key(KeyCode.SPACE, KeyCode.ENTER)
                : key(KeyCode.NUMPAD0, KeyCode.DIGIT0);
    }

    // --- AGGIORNAMENTO E ASSEGNAZIONE ---
    public void update() {
        controllerManager.update();

        // Controllo disconnessioni fisiche (solo per i pad)
        if (p1Index >= 0 && !controllerManager.getState(p1Index).isConnected) {
            System.out.println("Giocatore 1 DISCONNESSO");
            p1Index = UNASSIGNED;
        }
        if (p2Index >= 0 && !controllerManager.getState(p2Index).isConnected) {
            System.out.println("Giocatore 2 DISCONNESSO");
            p2Index = UNASSIGNED;
        }

        // Assegnazione Automatica (Drop-in) - controller
        for (int i = 0; i < controllerManager.getNumControllers(); i++) {
            ControllerState state = controllerManager.getState(i);
            if (state.isConnected && (state.a || state.b || state.x || state.y || state.start)) {
                tryAssign(i, "Pad index: " + i);
            }
        }

        // Assegnazione Automatica (Drop-in) - tastiera
        if (kbJoin(KEYBOARD_1)) tryAssign(KEYBOARD_1, "Tastiera WASD");
        if (kbJoin(KEYBOARD_2)) tryAssign(KEYBOARD_2, "Tastiera Frecce");
    }

    private void tryAssign(int index, String description) {
        if (index == p1Index || index == p2Index) return;
        if (p1Index == UNASSIGNED) {
            p1Index = index;
            System.out.println("Giocatore 1 UNITO (" + description + ")");
        } else if (p2Index == UNASSIGNED) {
            p2Index = index;
            System.out.println("Giocatore 2 UNITO (" + description + ")");
        }
    }

    // --- STATO VIRTUALE (pad o tastiera) ---
    private static final class Input {
        double lx, ly;
        boolean a, b, x, y, start, lb, rb;
        double lt, rt;
    }

    private Input getState(int playerNumber) {
        int index = (playerNumber == 1) ? p1Index : p2Index;
        if (index >= 0) {
            ControllerState s = controllerManager.getState(index);
            Input in = new Input();
            in.lx = s.leftStickX; in.ly = s.leftStickY;
            in.a = s.a; in.b = s.b; in.x = s.x; in.y = s.y; in.start = s.start;
            in.lb = s.lb; in.rb = s.rb;
            in.lt = s.leftTrigger; in.rt = s.rightTrigger;
            return in;
        }
        if (index == KEYBOARD_1) {
            Input in = new Input();
            in.lx = (key(KeyCode.D) ? 1 : 0) - (key(KeyCode.A) ? 1 : 0);
            in.ly = (key(KeyCode.W) ? 1 : 0) - (key(KeyCode.S) ? 1 : 0); // Y positivo verso l'alto
            in.a = key(KeyCode.SPACE, KeyCode.ENTER);
            in.x = key(KeyCode.J, KeyCode.U, KeyCode.I);
            in.y = key(KeyCode.K);
            in.b = key(KeyCode.L);
            in.rt = key(KeyCode.U) ? 1 : 0;   // Gancio  = R2 + X
            in.lt = key(KeyCode.I) ? 1 : 0;   // Hadouken = L2 + X
            in.lb = key(KeyCode.Q);
            in.rb = key(KeyCode.E);
            in.start = key(KeyCode.ESCAPE, KeyCode.P);
            return in;
        }
        if (index == KEYBOARD_2) {
            Input in = new Input();
            in.lx = (key(KeyCode.RIGHT) ? 1 : 0) - (key(KeyCode.LEFT) ? 1 : 0);
            in.ly = (key(KeyCode.UP) ? 1 : 0) - (key(KeyCode.DOWN) ? 1 : 0);
            in.a = key(KeyCode.NUMPAD0, KeyCode.DIGIT0);
            in.x = key(KeyCode.NUMPAD1, KeyCode.NUMPAD4, KeyCode.NUMPAD5, KeyCode.DIGIT1, KeyCode.DIGIT4, KeyCode.DIGIT5);
            in.y = key(KeyCode.NUMPAD2, KeyCode.DIGIT2);
            in.b = key(KeyCode.NUMPAD3, KeyCode.DIGIT3);
            in.rt = key(KeyCode.NUMPAD4, KeyCode.DIGIT4) ? 1 : 0;
            in.lt = key(KeyCode.NUMPAD5, KeyCode.DIGIT5) ? 1 : 0;
            in.lb = key(KeyCode.NUMPAD7, KeyCode.DIGIT7);
            in.rb = key(KeyCode.NUMPAD9, KeyCode.DIGIT9);
            in.start = key(KeyCode.BACK_SPACE);
            return in;
        }
        return null; // Giocatore senza input assegnato
    }

    // --- METODI PER IL MOVIMENTO ---
    public double getLeftStickX(int playerNumber) {
        Input s = getState(playerNumber);
        return (s != null && Math.abs(s.lx) > 0.15) ? s.lx : 0.0;
    }

    public double getLeftStickY(int playerNumber) {
        Input s = getState(playerNumber);
        return (s != null && Math.abs(s.ly) > 0.15) ? s.ly : 0.0;
    }

    // --- AZIONI ---
    public boolean isJumpButtonPressed(int p)   { Input s = getState(p); return s != null && s.a; }
    public boolean isPauseButtonPressed(int p)  { Input s = getState(p); return s != null && s.start; }
    public boolean isCrouchButtonPressed(int p) { Input s = getState(p); return s != null && s.b; }
    public boolean isPunchButtonPressed(int p)  { Input s = getState(p); return s != null && s.x; }
    public boolean isHookButtonPressed(int p)   { Input s = getState(p); return s != null && s.x && s.rt > 0.5; }
    public boolean isKickButtonPressed(int p)   { Input s = getState(p); return s != null && s.y; }
    public boolean isHadoukenButtonPressed(int p) { Input s = getState(p); return s != null && s.x && s.lt > 0.5; }
    public boolean isDefendButtonPressed(int p) { Input s = getState(p); return s != null && s.b; }
    public boolean isL1ButtonPressed(int p)     { Input s = getState(p); return s != null && s.lb; }
    public boolean isR1ButtonPressed(int p)     { Input s = getState(p); return s != null && s.rb; }

    // --- GESTIONE EMERGENZA E STATO ---
    public boolean isPlayer1Connected() { return p1Index != UNASSIGNED; }
    public boolean isPlayer2Connected() { return p2Index != UNASSIGNED; }

    public boolean hasLostControllers(int requiredPlayers) {
        if (requiredPlayers == 1) return !isPlayer1Connected();
        if (requiredPlayers == 2) return !isPlayer1Connected() || !isPlayer2Connected();
        return false;
    }

    public void rescanControllers() {
        System.out.println("🔄 Riavvio forzato del driver USB (Jamepad)...");
        controllerManager.quitSDLGamepad();
        controllerManager.initSDLGamepad();
        p1Index = UNASSIGNED;
        p2Index = UNASSIGNED;
    }

    public void chiudiTutto() {
        controllerManager.quitSDLGamepad();
    }
}
