package pgsf.model;

import pgsf.utils.Rect;
import pgsf.utils.Point;

public class paolo extends Player {
    

    public paolo(Point spawn) {
        super(spawn);
        this.renderOffsetX = 0.0; 
        this.renderOffsetY = 0.0;
        
        this.maxHealth = 200;
        this.health = this.maxHealth;
        this.parryStunDuration = 1200;
        
        this.displayName = "Paolo";
        this.pfpPath = "/Sprites/ryuPFP.png";
        
        this.jumpStrength = -10.0;
        this.gravity = 0.2;
        this.speed = 2.5;
        
        this.punchDamage = 10.0;
        
        this.kickDamage = 12.0; // Danno del calcio
        this.kickWidth = 30.0; // Larghezza della hitbox del calcio
        this.kickHeight = 20.0; // Altezza della hitbox del calcio

        this.projectileAnimFrameDuration = 80;
        
        this.atlasPath = "/Sprites/paoloAtlas.png";
        this.atlas = new TextureAtlas("/Sprites/paolo_atlas_manifest.json");
        
        this.baseRenderScale = 2.125; // Sprite a 160px: 4 * 85 / 160, stessa altezza a schermo degli altri

        this.renderScale = this.baseRenderScale;
       
        // Chiedi all'atlas le dimensioni del primo frame (es. riga 0, colonna 0)
        Rect defaultFrame = this.atlas.getFrame(0, 0, 0);

        // La Hitbox si adatta matematicamente alla grafica usando la stessa scala
        // Quel .70 stringe un po la hitbox
        this.width = defaultFrame.getWidth()*.70 * this.renderScale;
        this.height = defaultFrame.getHeight() * this.renderScale;

        this.getBoundingBox().updateSize(this.width, this.height);
    
        // SALVI TUTTO NEI VALORI BASE (inclusi width, height e baseRenderScale)
        this.saveBaseStats();

        // Mappa delle animazioni basata sulle sezioni del JSON (row e col)
        // --- Generate da video_pipeline.py (frame veri dai video) ---
        animations.put(AnimState.IDLE_RIGHT, new AnimData(0, 0, 4, 110, true));
        animations.put(AnimState.IDLE_LEFT, new AnimData(0, 0, 4, 110, true));
        animations.put(AnimState.MENU_IDLE, new AnimData(0, 0, 4, 150, true));
        animations.put(AnimState.PUNCH_RIGHT, new AnimData(1, 0, 3, 110, false));   // jab.mp4
        animations.put(AnimState.PUNCH_LEFT, new AnimData(1, 0, 3, 110, false));
        animations.put(AnimState.HOOK_RIGHT, new AnimData(1, 2, 3, 110, false));    // cross.mp4
        animations.put(AnimState.HOOK_LEFT, new AnimData(1, 2, 3, 110, false));
        animations.put(AnimState.HADOUKEN_RIGHT, new AnimData(5, 0, 5, this.projectileAnimFrameDuration, false));
        animations.put(AnimState.HADOUKEN_LEFT, new AnimData(5, 0, 5, this.projectileAnimFrameDuration, false));

        // --- PROVVISORIE: mancano ancora le clip, usano frame esistenti ---
        // (senza un'animazione per ogni stato il gioco va in crash)
        // Quando registri la clip, rilancia la pipeline e sostituisci la riga.
        animations.put(AnimState.WALK_RIGHT, new AnimData(0, 0, 4, 75, true));         // walk.mp4
        animations.put(AnimState.WALK_LEFT, new AnimData(0, 0, 4, 75, true));
        animations.put(AnimState.TURN, new AnimData(0, 0, 1, 5, false));               // turn.mp4
        animations.put(AnimState.JUMP_RIGHT, new AnimData(0, 0, 1, 80, false));        // jump.mp4
        animations.put(AnimState.JUMP_LEFT, new AnimData(0, 0, 1, 80, false));
        animations.put(AnimState.CROUCH_RIGHT, new AnimData(0, 0, 1, 400, false));     // crouch.mp4
        animations.put(AnimState.CROUCH_LEFT, new AnimData(0, 0, 1, 400, false));
        animations.put(AnimState.BLOCK_RIGHT, new AnimData(0, 0, 1, 50, false));       // block.mp4
        animations.put(AnimState.BLOCK_LEFT, new AnimData(0, 0, 1, 50, false));
        animations.put(AnimState.CROUCH_BLOCK_RIGHT, new AnimData(0, 0, 1, 0, false));
        animations.put(AnimState.CROUCH_BLOCK_LEFT, new AnimData(0, 0, 1, 0, false));
        animations.put(AnimState.KICK_RIGHT, new AnimData(1, 2, 3, 40, false));        // kick.mp4 (ora: cross)
        animations.put(AnimState.KICK_LEFT, new AnimData(1, 2, 3, 40, false));
        animations.put(AnimState.PUNCH_CROUCH_RIGHT, new AnimData(1, 0, 3, 40, false)); // crouch_punch.mp4 (ora: jab)
        animations.put(AnimState.PUNCH_CROUCH_LEFT, new AnimData(1, 0, 3, 40, false));
        animations.put(AnimState.HURT_RIGHT, new AnimData(0, 0, 1, 100, false));       // hurt.mp4
        animations.put(AnimState.HURT_LEFT, new AnimData(0, 0, 1, 100, false));
        animations.put(AnimState.HURT_CROUCH_RIGHT, new AnimData(0, 0, 1, 100, false)); // hurt_crouch.mp4
        animations.put(AnimState.HURT_CROUCH_LEFT, new AnimData(0, 0, 1, 100, false));
        // Proiettile: stessi frame di Ryu, presi dall'atlas di Ryu
        // (l'atlas di Paolo non ha i frame del proiettile)
        this.projectileAtlasPath = "/Sprites/paletteDiverseRyu/ryu_darkgreen_chromakey.png";
        this.projectileAtlas = new TextureAtlas("/Sprites/ryuAtlasManifest.json");
        animations.put(AnimState.PROJECTILE, new AnimData(5, 1, 2, 80, true));
        animations.put(AnimState.PROJECTILE_IMPACT, new AnimData(5, 3, 4, 70, false));

        // ==========================================
        // MOSSE SPECIALI
        // ==========================================
        // Animazioni PROVVISORIE: usano i frame dell'idle finché nell'atlas
        // non ci sono quelli veri. Basta cambiare (riga, colonna, frame).
        animations.put(AnimState.RISING_RIGHT, new AnimData(0, 0, 4, 100, false));
        animations.put(AnimState.RISING_LEFT, new AnimData(0, 0, 4, 100, false));
        animations.put(AnimState.SPIN_RIGHT, new AnimData(0, 0, 4, 60, true));
        animations.put(AnimState.SPIN_LEFT, new AnimData(0, 0, 4, 60, true));

        // Montante: avanti, giù, giù-avanti + PUGNO
        // 18 danni, spinta 1.3x il salto, invulnerabile 120 ms, colpisce tra 40 e 350 ms
        specialMoves.add(new SpecialMove("Montante", MotionBuffer.FORWARD_DOWN_FORWARD,
            SpecialMove.Button.PUNCH, 400, SoundEvent.HOOK_SWING,
            p -> new RisingMove(p, p.isFacingRight() ? AnimState.RISING_RIGHT : AnimState.RISING_LEFT,
                                18.0, 1.3, 0.6, 120, 40, 350)));

        // Calcio rotante: giù, giù-indietro, indietro + CALCIO
        // fino a 3 colpi da 6 danni, avanza a 1.5x la camminata per 600 ms
        specialMoves.add(new SpecialMove("Calcio rotante", MotionBuffer.QUARTER_CIRCLE_BACK,
            SpecialMove.Button.KICK, 400, SoundEvent.KICK_SWING,
            p -> new SpinMove(p, p.isFacingRight() ? AnimState.SPIN_RIGHT : AnimState.SPIN_LEFT,
                              6.0, 3, 1.5, 80, 600, 150)));

        // --- INIZIO CODICE COLORI DELLE SKIN ---

    }

    public TextureAtlas getAtlas() {
        return atlas;
    }
}