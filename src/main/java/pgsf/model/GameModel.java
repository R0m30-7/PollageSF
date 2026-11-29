package pgsf.model;

import java.util.ArrayList;
import java.util.List;

import pgsf.utils.GameConfig;
import pgsf.utils.Point;

import java.util.ArrayDeque;
import java.util.Queue;

public class GameModel implements IReadOnlyGameModel{
    private Player player1;     // Cervello dei player
    private Player player2;
    
    // L'arena è larga il doppio dello schermo
    private double worldWidth = pgsf.utils.Settings.getInstance().getWindowWidth() * 2;
    
    // Posizione X della telecamera
    private double cameraX = 0;
    
    // Variabili per memorizzare il salto nel frame precedente
    private boolean wasP1JumpHeld = false;
    private boolean wasP2JumpHeld = false;
    
    // Variabili per memorizzare il pugno nel frame precedente
    private boolean wasP1PunchHeld = false;
    private boolean wasP2PunchHeld = false;

    private boolean wasP1HookHeld = false;
    private boolean wasP2HookHeld = false;

    // Variabili per memorizzare il calcio nel frame precedente
    private boolean wasP1KickHeld = false;
    private boolean wasP2KickHeld = false;

    private boolean wasP1HadoukenHeld = false;
    private boolean wasP2HadoukenHeld = false;

    // Memorizzazione dimensioni per l'aggiornamento in tempo reale della finestra
    private double currentWindowWidth = 1920;
    private double currentWindowHeight = 1080;
    
    // Definizione della posizione del pavimento
    private double GROUND_LEVEL;
    private double currentGroundRatio = 0.9;    // La posizione precisa del pavimento nelle mappe, e il ratio serve per tenerlo preciso in tutte le risoluzioni
    private double currentGroundLevel;
    
    // Variabili per la gestione della fine del gioco
    private boolean isGameOver = false;
    private int winner = 0;     // 0 = pareggio, 1 = P1, 2 = P2
    private static final long MATCH_DURATION_NS = 120L * 1_000_000_000L;
    private long remainingTimeNs = MATCH_DURATION_NS;

    // Storico della levetta per riconoscere le mosse speciali
    private final MotionBuffer p1Motion = new MotionBuffer();
    private final MotionBuffer p2Motion = new MotionBuffer();

    private List<Projectile> projectiles;
    // Coda degli eventi sonori generati nel tick corrente
    private final Queue<SoundEvent> soundQueue = new ArrayDeque<>();

    public Queue<SoundEvent> pollSoundEvents() {
        Queue<SoundEvent> currentEvents = new ArrayDeque<>(soundQueue);
        soundQueue.clear();
        return currentEvents;
    }
    // Il costruttore richiede larghezza e altezza dello sfondo per il calcolo dei bordi
    public GameModel(double bgWidth, double bgHeight) {
    	// Imposto la larghezza del mondo come quella dell'immagine
    	this.worldWidth = bgWidth;
    	// Imposto il pavimento della scena
    	this.GROUND_LEVEL = currentWindowHeight - 100;      // Cambiare il valore non serve a niente, perché viene ricalcolato al momento del caricamento della mappa
    	
    	// Calcoliamo la y per spawnare i giocatori con i piedi per terra
    	double spawnY = this.GROUND_LEVEL - GameConfig.pHeight;
    	
        // Spawn dei giocatori al centro del mondo (scelgo di base la classe Ryu)
        // Necessario per assegnare a un gamepad un giocatore spcifico
    	player1 = new Ryu(new Point(worldWidth / 2 - 200, spawnY)); 
        player2 = new Ryu(new Point(worldWidth / 2 + 200, spawnY));
        
        // Impostiamo le direzioni iniziali
        player1.setFacingRight(true); 
        player2.setFacingRight(false);
        projectiles = new ArrayList<>();
    }

    public Player getPlayer1() { return player1; }
    public Player getPlayer2() { return player2; }
    public double getCameraX() { return cameraX; }	// Serve alla View

    public void update(IReadOnlyInput input) {
        // Scaliamo il timer esattamente della durata di un tick fisico
        if(!isGameOver && remainingTimeNs > 0){
            remainingTimeNs -= GameConfig.TIME_PER_TICK;
            if(remainingTimeNs < 0){
                remainingTimeNs = 0;
            }
        }

    	// Aggiornamento tick per la durata dei pugni (se l'animazione è finita, resetta lo stato)
    	player1.updateTicks();
    	player2.updateTicks();

        updatePlayersInput(input);

        updateProjectiles();
        
        // --- LOGICA DI COMBATTIMENTO (attacker, defender) ---
        handleCombat(player1, player2);
        handleCombat(player2, player1);

        // LIMITI DEL MONDO (Muri invisibili)
        // Impediamo ai giocatori di uscire dall'arena totale (WORLD_WIDTH)
        keepPlayerInBounds(player1);
        keepPlayerInBounds(player2);

        // Controllo collisione tra i due giocatori
        collisionDetection(player1, player2);

        updateCamera();

        finalizePlayerFrame(player1);
        finalizePlayerFrame(player2);

        checkGameOver();
    }
    // ==========================================
    //      IL MOTORE DEI DANNI E COLLISIONI
    // ==========================================
    private void handleCombat(Player attacker, Player defender) {
        if (attacker == defender) return;

        Move currentAttack = attacker.getActiveMove();
        if (currentAttack == null) return;
        if (defender.isInvincible()) return; // Fase invulnerabile (es. inizio del montante)

        Hitbox attackHitbox = currentAttack.getActiveHitbox();
        if (attackHitbox != null && attackHitbox.intersects(defender.getBoundingBox())) {
            currentAttack.setHasHit(true);
            double baseDamage = currentAttack.getDamage();

            if (defender.isDefending() && isDefenderFacingThreat(defender, attacker.getPosition().getX())) {
                resolveMeleeBlockOrParry(attacker, defender, baseDamage);
            } else {
                defender.takeDamage((int) baseDamage);
                defender.setHurt(true);
                soundQueue.add(SoundEvent.HIT);
            }
        }
    }

    // Gestisce il calcolo dei frame per distinguere tra Parry perfetto e parata parziale
    private void resolveMeleeBlockOrParry(Player attacker, Player defender, double baseDamage) {
        long blockDuration = System.currentTimeMillis() - defender.getBlockStartTime();

        AnimData blockData = defender.getBlockAnimData();
        long timePerFrameMs = blockData.speedNs / 1_000_000L;
        int totalFrames = blockData.frameCount;

        int currentBlockFrame = (int) (blockDuration / timePerFrameMs);

        if (currentBlockFrame >= totalFrames - 1) {
            // Parry perfetto: nessun danno, l'attaccante NON viene bloccato,
            // ma chi ha parato riceve una leggera spinta all'indietro
            boolean attackerOnRight = attacker.getPosition().getX() > defender.getPosition().getX();
            defender.push(attackerOnRight ? -1 : 1);
            soundQueue.add(SoundEvent.PARRY);
        } else {
            double blockPercentage = (double) (currentBlockFrame + 1) / totalFrames;
            double damageMultiplier = 1.0 - blockPercentage;
            double finalDamage = baseDamage * damageMultiplier;

            defender.takeDamage((int) finalDamage);
            soundQueue.add(SoundEvent.BLOCK);
        }
    }
    
    private void collisionDetection(Player p1, Player p2) {
        // Controllo collisione tra i due giocatori
        if (p1.getBoundingBox().intersects(p2.getBoundingBox())) {
        // Calcoliamo il punto centrale dei due giocatori per capire chi sta a destra e chi a sinistra
            double p1CenterX = p1.getPosition().getX() + (p1.getWidth() / 2.0);
            double p2CenterX = p2.getPosition().getX() + (p2.getWidth() / 2.0);
            
            // Profondità della sovrapposizione orizzontale
            double overlap = (p1.getWidth() / 2.0 + p2.getWidth() / 2.0) - Math.abs(p1CenterX - p2CenterX);
            
            if (overlap > 0) {
                // Spingiamo i giocatori verso l'esterno in egual misura (metà a testa)
                double pushDist = overlap / 2.0;
                
                if (p1CenterX < p2CenterX) {
                    p1.setPosition(new Point(p1.getPosition().getX() - pushDist, p1.getPosition().getY()));
                    p2.setPosition(new Point(p2.getPosition().getX() + pushDist, p2.getPosition().getY()));
                } else {
                    p1.setPosition(new Point(p1.getPosition().getX() + pushDist, p1.getPosition().getY()));
                    p2.setPosition(new Point(p2.getPosition().getX() - pushDist, p2.getPosition().getY()));
                }
                
                // Aggiorniamo le bounding box dopo lo spostamento
                p1.getBoundingBox().updatePosition(p1.getPosition());
                p2.getBoundingBox().updatePosition(p2.getPosition());
            }
        }
    }

    // Metodo di supporto per i muri invisibili dell'arena
    private void keepPlayerInBounds(Player p) {
        double currentX = p.getPosition().getX();
        // Controllo muro sinistro
        if (currentX < 0) {
            p.setPosition(new Point(0, p.getPosition().getY()));
        } 
        // Controllo muro destro (tenendo conto dello spessore del giocatore dalla sua bounding box)
        else if (currentX > worldWidth - p.getWidth()) {
            p.setPosition(new Point(worldWidth - p.getWidth(), p.getPosition().getY()));
        }
        // Aggiorniamo la bounding box logica per riflettere la posizione bloccata
        p.getBoundingBox().updatePosition(p.getPosition());

    }
    
    // Metodo per impedire ai giocatori di uscire dall'inquadratura della telecamera
    private void keepPlayerOnScreen(Player p) {
        // Il bordo sinistro dello schermo corrisponde esattamente a dove si trova la telecamera
        double leftScreenEdge = cameraX;
        
        // Il bordo destro dello schermo è la telecamera + la larghezza della finestra,
        // a cui sottraiamo la larghezza del giocatore per non far uscire metà del suo corpo
        double rightScreenEdge = cameraX + currentWindowWidth - p.getWidth();

        double currentX = p.getPosition().getX(); // Oppure p.getX() a seconda di come l'hai chiamato

        // Controllo se esce a SINISTRA dello schermo
        if (currentX < leftScreenEdge) {
            p.setPosition(new Point(leftScreenEdge, p.getPosition().getY()));
            p.getBoundingBox().updatePosition(p.getPosition());
        } 
        // Controllo se esce a DESTRA dello schermo
        else if (currentX > rightScreenEdge) {
            p.setPosition(new Point(rightScreenEdge, p.getPosition().getY()));
            p.getBoundingBox().updatePosition(p.getPosition());
        }
    }
    
    // Aggiornare larghezza, altezza e pavimento della finestra
    public void updateWindowSize(double newWidth, double newHeight, double newWorldWidth,double scale) {
        this.currentWindowWidth = newWidth;
        this.currentWindowHeight = newHeight;
        
        // --- SCALING ---
        // Bilanciamento del gioco fatto su uno schermo 1080p.
        player1.updateDynamicScale(scale);
        player2.updateDynamicScale(scale);
        // ------------------------------
        
        // Ricalcolo del pavimento in tempo reale
        this.currentGroundLevel = this.currentWindowHeight * this.currentGroundRatio;   // currentGroundRatio viene impostato a ogni cambio mappa
        
        // Il mondo di gioco si allarga e restringe in base allo zoom dello sfondo
        this.worldWidth = newWorldWidth;

        /*  Non serve perché la finestra non si può ridimensionare al di fuori delle impostazioni
        // Sistema di sicurezza: se il giocatore rimpicciolisce la finestra di scatto,
        // i personaggi potrebbero trovarsi "sotto" al pavimento. Li tiriamo su.
        if (player1.getPosition().getY() + player1.getHeight() > this.currentGroundLevel) {
            player1.setPosition(new Point(player1.getPosition().getX(), this.currentGroundLevel - player1.getHeight()));
            player1.getBoundingBox().updatePosition(player1.getPosition());
        }
        if (player2.getPosition().getY() + player2.getHeight() > this.currentGroundLevel) {
            player2.setPosition(new Point(player2.getPosition().getX(), this.currentGroundLevel - player2.getHeight()));
            player2.getBoundingBox().updatePosition(player2.getPosition());
        }
        */
    }
    
    // Imposta il Ratio, necessario per trovare il punto corretto quando si cambia dimensione (rispetto a 1080)
    public void setGroundLevelRatio(double ratio) {
    	this.currentGroundRatio = ratio;
        // Calcola subito il pavimento in pixel moltiplicando l'altezza per la percentuale
        this.currentGroundLevel = this.currentWindowHeight * this.currentGroundRatio;
    }
    
    // Metodo universale per lo spawn. Con "skin" si intende il colore 
    public void spawnPlayers(CharacterFactory f1, CharacterFactory f2, int skin1, int skin2) {
        // Le coordinate sono decise solo qui
        // Possiamo usare delle proporzioni rispetto alla larghezza del mondo (worldWidth)
        double spawnX1 = worldWidth * 0.2; 
        double spawnX2 = worldWidth * 0.8;
        double spawnY = 0; // Verranno poi appoggiati al suolo da applyPhysics o setGroundLevel

        this.player1 = f1.create(new Point(spawnX1, spawnY));
        this.player1.setSkinIndex(skin1);
        this.player2 = f2.create(new Point(spawnX2, spawnY));
        this.player2.setSkinIndex(skin2);

        this.player2.setFacingRight(false); // Il P2 guarda sempre a sinistra all'inizio

        // Reset del timer e stato partita all'inizio dello scontro
        this.remainingTimeNs = MATCH_DURATION_NS;
        this.isGameOver = false;
        this.winner = 0;
    }
    
    // --- INIEZIONE DEI GIOCATORI SELEZIONATI ---
    // Questo serve perché altrimenti, anche se il giocatore scegliesse il personaggio dalla mappa dei
    // personaggi, vedrebbe comunque che il suo giocatore risulta quello inizializato nel costruttore
    // del GameModel()
    public void setPlayers(Player p1, Player p2) {
        this.player1 = p1;
        this.player2 = p2;
        // Se nel GameModel gestisci anche le posizioni di spawn, 
        // puoi riposizionarli qui (es: p1.setPosition(...))
    }
    @Override
    public List<? extends IReadOnlyProjectile> getProjectiles() {
            return projectiles;
    }
    
    public boolean getIsGameOver() { return isGameOver; }
    public int getWinner() { return winner; }

    // --- Metodi helper ---
    private void checkForProjectileSpawn(Player currentPlayer) {
        // --- GESTIONE PROIETTILI PLAYER ---
        // La RangedMove decide da sola quando sparare (ultimo frame dell'animazione)
        // e restituisce il proiettile una sola volta grazie a hasFired
        if (currentPlayer.getActiveMove() instanceof RangedMove ranged) {
            Projectile p = ranged.createProjectile();
            if (p != null) {
                projectiles.add(p);
            }
        }
    }

    // Gestisce la lettura degli input, la fisica e l'aggiornamento dei flag per entrambi i giocatori
    private void updatePlayersInput(IReadOnlyInput input) {
        // --- Lettura input attuali ---
        boolean isP1JumpHeld = input.isJumpButtonPressed(1);
        boolean isP2JumpHeld = input.isJumpButtonPressed(2);

        boolean isP1PunchHeld = input.isPunchButtonPressed(1);
        boolean isP2PunchHeld = input.isPunchButtonPressed(2);

        boolean isP1KickHeld = input.isKickButtonPressed(1);
        boolean isP2KickHeld = input.isKickButtonPressed(2);

        boolean isP1HookHeld = input.isHookButtonPressed(1);
        boolean isP2HookHeld = input.isHookButtonPressed(2);

        boolean isP1HadoukenHeld = input.isHadoukenButtonPressed(1);
        boolean isP2HadoukenHeld = input.isHadoukenButtonPressed(2);

        // --- Fisica del salto ---
        player1.applyPhysics(this.currentGroundLevel, isP1JumpHeld);
        player2.applyPhysics(this.currentGroundLevel, isP2JumpHeld);

        // --- Azioni Giocatore 1 (passiamo solo i trigger "appena premuto") ---
        handleSinglePlayerActions(
            player1, 1, input,
            isP1JumpHeld && !wasP1JumpHeld,
            isP1PunchHeld && !wasP1PunchHeld,
            isP1HookHeld && !wasP1HookHeld,
            isP1KickHeld && !wasP1KickHeld,
            isP1HadoukenHeld && !wasP1HadoukenHeld
        );

        // --- Azioni Giocatore 2 ---
        handleSinglePlayerActions(
            player2, 2, input,
            isP2JumpHeld && !wasP2JumpHeld,
            isP2PunchHeld && !wasP2PunchHeld,
            isP2HookHeld && !wasP2HookHeld,
            isP2KickHeld && !wasP2KickHeld,
            isP2HadoukenHeld && !wasP2HadoukenHeld
        );

        // --- Salvataggio stato input per il frame successivo ---
        wasP1JumpHeld = isP1JumpHeld;
        wasP2JumpHeld = isP2JumpHeld;
        wasP1PunchHeld = isP1PunchHeld;
        wasP2PunchHeld = isP2PunchHeld;
        wasP1KickHeld = isP1KickHeld;
        wasP2KickHeld = isP2KickHeld;
        wasP1HookHeld = isP1HookHeld;
        wasP2HookHeld = isP2HookHeld;
        wasP1HadoukenHeld = isP1HadoukenHeld;
        wasP2HadoukenHeld = isP2HadoukenHeld;
    }

    // Logica unificata per il singolo giocatore (vale sia per P1 che per P2)
    private void handleSinglePlayerActions(
            Player player, int playerNum, IReadOnlyInput input,
            boolean jumpJustPressed, boolean punchJustPressed,
            boolean hookJustPressed, boolean kickJustPressed,
            boolean hadoukenJustPressed) {

        if (player.isStunned()) {
            player.setDefending(false);
            return;
        }

        double stickX = input.getLeftStickX(playerNum);
        double stickY = input.getLeftStickY(playerNum);

        // --- MOSSE SPECIALI: controllate prima di tutto il resto ---
        MotionBuffer motion = (playerNum == 1) ? p1Motion : p2Motion;
        motion.record(stickX, stickY, player.isFacingRight());
        if (trySpecialMove(player, motion, punchJustPressed, kickJustPressed)) {
            return;
        }

        // Attiva il crouch se la levetta è spinta verso il basso e il player è a terra
        player.setCrouching(stickY > 0.5 && player.isGrounded());

        if (!player.isCrouching()) {
            handleStandingActions(player, stickX, jumpJustPressed, punchJustPressed, hookJustPressed, kickJustPressed, hadoukenJustPressed);
        } else {
            handleCrouchingActions(player, punchJustPressed);
        }

        // La parata è permessa sia in piedi che da accovacciati
        player.setDefending(input.isDefendButtonPressed(playerNum));
    }

    // Se la levetta ha appena eseguito la sequenza di una speciale del personaggio
    // e si preme il tasto giusto, la mossa parte. Restituisce true se è partita.
    private boolean trySpecialMove(Player player, MotionBuffer motion,
                                   boolean punchJustPressed, boolean kickJustPressed) {
        if (!punchJustPressed && !kickJustPressed) return false;
        if (player.getActiveMove() != null || player.isDefending() || player.isHurt() || !player.isGrounded()) return false;

        for (SpecialMove special : player.getSpecialMoves()) {
            boolean buttonOk = (special.button == SpecialMove.Button.PUNCH) ? punchJustPressed : kickJustPressed;
            if (buttonOk && motion.matches(special.motion, special.inputWindowMs)) {
                player.setCrouching(false); // Le speciali partono sempre in piedi
                player.executeMove(special.create(player));
                if (special.sound != null) soundQueue.add(special.sound);
                motion.clear();
                return true;
            }
        }
        return false;
    }

    private void handleStandingActions(
            Player player, double stickX,
            boolean jumpJustPressed, boolean punchJustPressed,
            boolean hookJustPressed, boolean kickJustPressed,
            boolean hadoukenJustPressed) {

        if (Math.abs(stickX) > 0.0) {
            player.moveHorizontal(stickX > 0 ? PlayerState.RIGHT : PlayerState.LEFT);
        }
        // Suona il salto solo se il giocatore può davvero saltare (è a terra e libero)
        if (jumpJustPressed && player.isGrounded() && player.getActiveMove() == null && !player.isDefending() && !player.isHurt()) {
            player.jump();
            soundQueue.add(SoundEvent.JUMP);
        }
        // Suona l'attacco solo se il giocatore non sta già facendo un'altra mossa o parando
        if (player.getActiveMove() == null && !player.isDefending() && !player.isStunned()) {
            if (hadoukenJustPressed) {
                AnimState state = player.isFacingRight() ? AnimState.HADOUKEN_RIGHT : AnimState.HADOUKEN_LEFT;
                player.executeMove(player.createRangedMove(state));
                soundQueue.add(SoundEvent.HADOUKEN);
            } else if (hookJustPressed) {
                AnimState state = player.isFacingRight() ? AnimState.HOOK_RIGHT : AnimState.HOOK_LEFT;
                player.executeMove(new MeleeMove(player, state, player.getHookDamage(), player.getHookWidth(), player.getHookHeight()));
                soundQueue.add(SoundEvent.HOOK_SWING);
            } else if (punchJustPressed) {
                AnimState state = player.isFacingRight() ? AnimState.PUNCH_RIGHT : AnimState.PUNCH_LEFT;
                player.executeMove(new MeleeMove(player, state, player.getPunchDamage(), player.getPunchWidth(), player.getPunchHeight()));
                soundQueue.add(SoundEvent.PUNCH_SWING);
            } else if (kickJustPressed) {
                AnimState state = player.isFacingRight() ? AnimState.KICK_RIGHT : AnimState.KICK_LEFT;
                player.executeMove(new MeleeMove(player, state, player.getKickDamage(), player.getKickWidth(), player.getKickHeight()));
                soundQueue.add(SoundEvent.KICK_SWING);
            }
        }
    }

    private void handleCrouchingActions(Player player, boolean punchJustPressed) {
        if (punchJustPressed && player.getActiveMove() == null && !player.isDefending() && !player.isStunned()) {
            AnimState state = player.isFacingRight() ? AnimState.PUNCH_CROUCH_RIGHT : AnimState.PUNCH_CROUCH_LEFT;
            player.executeMove(new MeleeMove(player, state, player.getPunchDamage(), player.getPunchWidth(), player.getPunchHeight()));
            soundQueue.add(SoundEvent.PUNCH_SWING);
        }
    }

    // Controlla spawn, movimento, collisioni e rimozione dei proiettili
    private void updateProjectiles() {
        checkForProjectileSpawn(player1);
        checkForProjectileSpawn(player2);

        for (Projectile p : projectiles) {
            p.update();

            // In fase d'impatto non si muove e non fa più danno: aspetta solo
            // la fine dell'animazione (gestita da Projectile.update())
            if (p.isImpacting()) continue;

            // Controllo uscita dai muri
            // e dal pavimento (i proiettili a parabola, come la granata, cadono a terra)
            if (p.getPosition().getX() < 0 || p.getPosition().getX() > worldWidth
                    || p.getPosition().getY() > currentGroundLevel) {
                p.setActive(false);
                continue;
            }

            // Controllo collisione (se appartiene a P1 colpisce P2 e viceversa)
            Player target = (p.getOwner() == player1) ? player2 : player1;
            if (!target.isInvincible() && p.getBoundingBox().intersects(target.getBoundingBox())) {
                resolveProjectileHit(p, target);
            }
        }

        // Rimuove i proiettili non più attivi
        projectiles.removeIf(p -> !p.isActive());
    }

    // Gestisce l'applicazione del danno quando un proiettile colpisce un bersaglio
    private void resolveProjectileHit(Projectile p, Player target) {
        boolean isFacingProjectile = isDefenderFacingThreat(target, p.getPosition().getX());

        if (target.isDefending() && isFacingProjectile) {
            int halvedDamage = (int) (p.getDamage() * 0.5);
            target.takeDamage(halvedDamage);
            soundQueue.add(SoundEvent.BLOCK);
        } else {
            target.takeDamage((int) p.getDamage());
            target.setHurt(true);
            soundQueue.add(SoundEvent.HIT);
        }

        // Non lo rimuoviamo subito: parte l'animazione d'impatto,
        // al termine della quale il proiettile si disattiva da solo
        p.startImpact();
    }

    // Riutilizzabile sia per i proiettili sia per gli attacchi corpo a corpo
    private boolean isDefenderFacingThreat(Player defender, double threatX) {
        boolean isThreatOnRight = threatX > defender.getPosition().getX();
        return (isThreatOnRight && defender.isFacingRight()) 
            || (!isThreatOnRight && !defender.isFacingRight());
    }

    // Calcola la posizione della telecamera con Deadzone e interpolazione lineare (LERP)
    private void updateCamera() {
        // Calcoliamo il fulcro (punto centrale) tra i due giocatori nel mondo assoluto
        double midpointX = (player1.getPosition().getX() + player2.getPosition().getX()) / 2.0;

        // Definiamo i limiti della "Deadzone" (25% a sinistra, 25% a destra)
        double leftThreshold = currentWindowWidth * 0.25;
        double rightThreshold = currentWindowWidth * 0.75;

        // Calcoliamo dove si trova il fulcro RISPETTO all'inquadratura attuale
        double screenMidpointX = midpointX - cameraX;

        // Calcolo della posizione target della telecamera (per la morbidezza del movimento)
        double targetCameraX = cameraX;

        // Muoviamo la telecamera SOLO se il fulcro esce dalla zona morta centrale
        if (screenMidpointX < leftThreshold) {
            // Il fulcro spinge troppo a sinistra, la telecamera arretra
            targetCameraX = midpointX - leftThreshold;
        } else if (screenMidpointX > rightThreshold) {
            // Il fulcro spinge troppo a destra, la telecamera avanza
            targetCameraX = midpointX - rightThreshold;
        }

        // "Clamp": Impediamo alla telecamera di mostrare il vuoto fuori dall'arena
        if (targetCameraX < 0) {
        	targetCameraX = 0; // Blocco al muro sinistro del mondo
        } else if (targetCameraX > (worldWidth - currentWindowWidth)) {
        	targetCameraX = worldWidth - currentWindowWidth; // Blocco al muro destro del mondo
        }

        // LERP (INTERPOLAZIONE LINEARE) - Movimento morbido della telecamera
        // Questo valore decide la morbidezza: 
        // 0.01 è lentissima, 0.1 è fluida ma reattiva, 1.0 è istantanea come prima.
        double cameraSpeed = 0.08;
        // La telecamera percorre solo una frazione della distanza verso il bersaglio
        cameraX += (targetCameraX - cameraX) * cameraSpeed;
    }

    // Aggiorna le animazioni, resetta il flag di movimento e blocca il giocatore nello schermo visibile
    private void finalizePlayerFrame(Player p) {
        p.updateAnimationState();
        // Reset del movimento
        p.isMoving = false;
        keepPlayerOnScreen(p);
    }

    // Controlla se uno dei due giocatori ha esaurito la salute
    private void checkGameOver() {
        if (!isGameOver) {
            if (player1.getHealth() <= 0 && player2.getHealth() <= 0) {
                isGameOver = true;
                winner = 0; // Doppio KO contemporaneo = Pareggio
                soundQueue.add(SoundEvent.KO);
            } else if (player1.getHealth() <= 0) {
                isGameOver = true;
                winner = 2; // Vince P2
                soundQueue.add(SoundEvent.KO);
            } else if (player2.getHealth() <= 0) {
                isGameOver = true;
                winner = 1; // Vince P1
                soundQueue.add(SoundEvent.KO);
            } else if (remainingTimeNs <= 0) {
                isGameOver = true;
                winner = 0; // Tempo scaduto = Pareggio
                soundQueue.add(SoundEvent.KO);
            }
        }
    }

    @Override public int getRemainingTimeSeconds(){
        // Usiamo Math.ceil così finché resta anche 0.1s mostra "1", e diventa "0" solo a tempo scaduto
        return (int) Math.ceil(remainingTimeNs / 1_000_000_000.0);
    }
}