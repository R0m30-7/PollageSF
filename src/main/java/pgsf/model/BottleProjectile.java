package pgsf.model;

import pgsf.utils.Point;

/**
 * Bottiglia lanciata da BottleThrowMove. Si muove e colpisce come un normale
 * Projectile, ma viene disegnata con una singola immagine (ruotata di 90 gradi
 * perché la foto e' in verticale) e quando colpisce sparisce subito, senza
 * animazione d'impatto.
 */
public class BottleProjectile extends Projectile {
    public static final String IMAGE_PATH = "/Sprites/proiettile/Peroni.png";
    public static final int ROTATION_DEGREES = 90;   // Da verticale a orizzontale (tappo in avanti)

    public BottleProjectile(Point position, boolean movingRight, double speed, double damage,
                            double width, double height, Player owner) {
        super(position, movingRight, speed, damage, width, height, owner);
    }

    @Override
    public void startImpact() {
        setActive(false);   // Nessuna animazione d'impatto: la bottiglia sparisce
    }

    @Override public String getSpriteImagePath() { return IMAGE_PATH; }
    @Override public int getSpriteRotation() { return ROTATION_DEGREES; }
}
