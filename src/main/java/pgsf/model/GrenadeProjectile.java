package pgsf.model;

import pgsf.utils.Point;

/**
 * Proiettile lanciato da GrenadeThrowMove: in orizzontale si muove come un
 * normale Projectile, in verticale ha una velocità che a ogni tick viene
 * aumentata dall'accelerazione (gravità), quindi descrive una parabola.
 * Quando tocca il pavimento il GameModel lo rimuove.
 */
public class GrenadeProjectile extends Projectile {
    public static final String[] IMAGE_PATHS = {
        "/Sprites/proiettile/carasio_argento.png",
        "/Sprites/proiettile/carasio_orange.png"
    };
    // Altezza / larghezza delle due immagini ritagliate (854x511 e 915x459)
    public static final double[] THICKNESS_RATIOS = { 511.0 / 854.0, 459.0 / 915.0 };

    private double velocityY;
    private final double accelerationY;
    private final int variant;

    public GrenadeProjectile(Point position, boolean movingRight, double speed, double damage,
                             double width, double height, Player owner,
                             double velocityY, double accelerationY, int variant) {
        super(position, movingRight, speed, damage, width, height, owner);
        this.velocityY = velocityY;
        this.accelerationY = accelerationY;
        this.variant = variant;
    }

    @Override
    public void update() {
        super.update();             // Movimento orizzontale
        if (!isActive()) return;
        velocityY += accelerationY; // La gravità lo fa rallentare in salita e accelerare in discesa
        translate(0, velocityY);
    }

    @Override
    public void startImpact() {
        setActive(false);   // Nessuna animazione d'impatto: il pesce sparisce
    }

    @Override public String getSpriteImagePath() { return IMAGE_PATHS[variant]; }
}
