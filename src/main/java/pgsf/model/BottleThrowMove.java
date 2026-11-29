package pgsf.model;

import pgsf.utils.Point;

/**
 * Variante di RangedMove: invece dell'onda energetica dell'hadouken il
 * personaggio lancia una bottiglia (BottleProjectile). Usata da Giulio e Andrea.
 */
public class BottleThrowMove extends RangedMove {
    // Lunghezza della bottiglia (orizzontale, dopo la rotazione) rispetto all'altezza del personaggio
    private static final double LENGTH_RATIO = 0.45;
    // Spessore / lunghezza della bottiglia nella foto (228 x 783 px dopo il ritaglio)
    private static final double THICKNESS_RATIO = 228.0 / 783.0;
    // La hitbox e' un po' piu' piccola della grafica, come per gli altri proiettili
    private static final double HITBOX_RATIO = 0.8;

    public BottleThrowMove(Player user, AnimState animState, double damage, double projectileSpeed) {
        super(user, animState, damage, projectileSpeed);
    }

    @Override
    protected Projectile buildProjectile() {
        double length = user.getHeight() * LENGTH_RATIO * HITBOX_RATIO;
        double thickness = length * THICKNESS_RATIO;

        // Parte davanti al personaggio, all'altezza delle mani (35% dell'altezza)
        double spawnX = user.isFacingRight()
            ? user.getPosition().getX() + user.getWidth()
            : user.getPosition().getX() - length;
        double spawnY = user.getPosition().getY() + (user.getHeight() * 0.35) - (thickness / 2.0);

        return new BottleProjectile(new Point(spawnX, spawnY), user.isFacingRight(),
                                    projectileSpeed, damage, length, thickness, user);
    }
}
