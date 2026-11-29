package pgsf.model;

import pgsf.utils.Rect;
import pgsf.utils.Point;

public class Andrea extends Player {

    public Andrea(Point spawn) {
        super(spawn);
        this.renderOffsetX = 0.0;
        this.renderOffsetY = 0.0;

        this.maxHealth = 200;
        this.health = this.maxHealth;
        this.parryStunDuration = 1200;

        this.displayName = "Andrea";
        this.pfpPath = "/Sprites/ryuPFP.png";

        this.jumpStrength = -10.0;
        this.gravity = 0.2;
        this.speed = 2.5;

        this.punchDamage = 10.0;

        this.kickDamage = 12.0; // Danno del calcio
        this.kickWidth = 30.0; // Larghezza della hitbox del calcio
        this.kickHeight = 20.0; // Altezza della hitbox del calcio

        this.projectileAnimFrameDuration = 80;

        this.atlasPath = "/Sprites/andreaAtlas.png";
        this.atlas = new TextureAtlas("/Sprites/andrea_atlas_manifest.json");

        this.baseRenderScale = 2.125; // Sprite a 160px: 4 * 85 / 160, stessa altezza a schermo degli altri

        this.renderScale = this.baseRenderScale;

        // Sprite un po' più larghi: dai video sembrano troppo stretti rispetto agli altri
        this.widthStretch = 1.15;

        // Chiedi all'atlas le dimensioni del primo frame (riga 0, colonna 0)
        Rect defaultFrame = this.atlas.getFrame(0, 0, 0);

        // La Hitbox si adatta alla grafica usando la stessa scala
        // Quel .70 stringe un po la hitbox
        this.width = defaultFrame.getWidth() * .70 * this.renderScale * this.widthStretch;
        this.height = defaultFrame.getHeight() * this.renderScale;

        this.getBoundingBox().updateSize(this.width, this.height);

        this.saveBaseStats();

        // Mappa delle animazioni basata sulle sezioni del JSON (row e col)
        // --- Generate da video_pipeline.py (frame veri dai video di Andrea) ---
        animations.put(AnimState.IDLE_RIGHT, new AnimData(0, 0, 4, 200, true));
        animations.put(AnimState.IDLE_LEFT, new AnimData(0, 0, 4, 200, true));
        animations.put(AnimState.MENU_IDLE, new AnimData(0, 0, 4, 300, true));
        animations.put(AnimState.WALK_RIGHT, new AnimData(0, 1, 5, 150, true));        // idle.mp4 (manca walk.mp4)
        animations.put(AnimState.WALK_LEFT, new AnimData(0, 1, 5, 150, true));
        animations.put(AnimState.JUMP_RIGHT, new AnimData(0, 2, 7, 160, false));
        animations.put(AnimState.JUMP_LEFT, new AnimData(0, 2, 7, 160, false));
        animations.put(AnimState.CROUCH_RIGHT, new AnimData(0, 4, 2, 400, false));
        animations.put(AnimState.CROUCH_LEFT, new AnimData(0, 4, 2, 400, false));
        animations.put(AnimState.BLOCK_RIGHT, new AnimData(0, 5, 2, 50, false));
        animations.put(AnimState.BLOCK_LEFT, new AnimData(0, 5, 2, 50, false));
        animations.put(AnimState.CROUCH_BLOCK_RIGHT, new AnimData(0, 6, 1, 0, false));
        animations.put(AnimState.CROUCH_BLOCK_LEFT, new AnimData(0, 6, 1, 0, false));
        animations.put(AnimState.PUNCH_RIGHT, new AnimData(1, 0, 3, 100, false));      // jab.mp4
        animations.put(AnimState.PUNCH_LEFT, new AnimData(1, 0, 3, 100, false));
        animations.put(AnimState.HOOK_RIGHT, new AnimData(1, 2, 3, 150, false));       // diretto.mp4
        animations.put(AnimState.HOOK_LEFT, new AnimData(1, 2, 3, 150, false));
        animations.put(AnimState.KICK_RIGHT, new AnimData(2, 0, 3, 40, false));
        animations.put(AnimState.KICK_LEFT, new AnimData(2, 0, 3, 40, false));

        // --- PROVVISORIE: mancano ancora le clip, usano frame esistenti ---
        // (senza un'animazione per ogni stato il gioco va in crash)
        animations.put(AnimState.PUNCH_CROUCH_RIGHT, new AnimData(1, 0, 3, 40, false)); // crouch_punch.mp4 (ora: jab)
        animations.put(AnimState.PUNCH_CROUCH_LEFT, new AnimData(1, 0, 3, 40, false));
        animations.put(AnimState.HADOUKEN_RIGHT, new AnimData(1, 2, 3, this.projectileAnimFrameDuration, false)); // hadouken.mp4 (ora: hook)
        animations.put(AnimState.HADOUKEN_LEFT, new AnimData(1, 2, 3, this.projectileAnimFrameDuration, false));
        animations.put(AnimState.HURT_RIGHT, new AnimData(0, 5, 2, 100, false));       // hurt.mp4 (ora: parata)
        animations.put(AnimState.HURT_LEFT, new AnimData(0, 5, 2, 100, false));
        animations.put(AnimState.HURT_CROUCH_RIGHT, new AnimData(0, 6, 1, 100, false)); // hurt_crouch.mp4 (ora: parata bassa)
        animations.put(AnimState.HURT_CROUCH_LEFT, new AnimData(0, 6, 1, 100, false));
        animations.put(AnimState.TURN, new AnimData(0, 0, 1, 5, false));               // turn.mp4 (ora: idle)

        // Proiettile: stessi frame di Ryu, presi dall'atlas di Ryu
        // (l'atlas di Andrea non ha i frame del proiettile)
        this.projectileAtlasPath = "/Sprites/paletteDiverseRyu/ryu_darkgreen_chromakey.png";
        this.projectileAtlas = new TextureAtlas("/Sprites/ryuAtlasManifest.json");
        animations.put(AnimState.PROJECTILE, new AnimData(5, 1, 2, 80, true));
        animations.put(AnimState.PROJECTILE_IMPACT, new AnimData(5, 3, 4, 70, false));

        // ==========================================
        // MOSSE SPECIALI
        // ==========================================
        // Animazioni PROVVISORIE: montante con i frame del hook, calcio rotante con quelli del calcio.
        animations.put(AnimState.RISING_RIGHT, new AnimData(1, 2, 3, 100, false));
        animations.put(AnimState.RISING_LEFT, new AnimData(1, 2, 3, 100, false));
        animations.put(AnimState.SPIN_RIGHT, new AnimData(2, 0, 3, 60, true));
        animations.put(AnimState.SPIN_LEFT, new AnimData(2, 0, 3, 60, true));

        // Montante: avanti, giù, giù-avanti + PUGNO
        specialMoves.add(new SpecialMove("Montante", MotionBuffer.FORWARD_DOWN_FORWARD,
            SpecialMove.Button.PUNCH, 400, SoundEvent.HOOK_SWING,
            p -> new RisingMove(p, p.isFacingRight() ? AnimState.RISING_RIGHT : AnimState.RISING_LEFT,
                                18.0, 1.3, 0.6, 120, 40, 350)));

        // Calcio rotante: giù, giù-indietro, indietro + CALCIO
        specialMoves.add(new SpecialMove("Calcio rotante", MotionBuffer.QUARTER_CIRCLE_BACK,
            SpecialMove.Button.KICK, 400, SoundEvent.KICK_SWING,
            p -> new SpinMove(p, p.isFacingRight() ? AnimState.SPIN_RIGHT : AnimState.SPIN_LEFT,
                              6.0, 3, 1.5, 80, 600, 150)));
    }

    // Al posto dell'hadouken lancia un carassio a parabola, come una granata
    @Override
    public RangedMove createRangedMove(AnimState state) {
        return new GrenadeThrowMove(this, state, getHadoukenDamage(), getHadoukenSpeed());
    }

    public TextureAtlas getAtlas() {
        return atlas;
    }
}
