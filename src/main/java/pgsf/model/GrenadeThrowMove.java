package pgsf.model;

import pgsf.utils.Point;

/**
 * Variante di RangedMove: il proiettile viene lanciato "a granata", cioè
 * parte verso l'alto e poi la gravità lo fa ricadere descrivendo una parabola.
 * Usata da Andrea, che lancia un carassio (pesce) argento o arancione.
 */
public class GrenadeThrowMove extends RangedMove {
    // Velocità verticale iniziale, in frazioni dell'altezza del personaggio per tick
    // (negativa = verso l'alto)
    private static final double START_VEL_Y_RATIO = -0.04;
    // Accelerazione verticale (gravità) che fa ricadere il proiettile, sempre in frazioni dell'altezza
    private static final double ACCEL_Y_RATIO = 0.002;
    // Lunghezza del pesce rispetto all'altezza del personaggio
    private static final double LENGTH_RATIO = 0.40;
    private static final double HITBOX_RATIO = 0.8;

    private final double velocityY;
    private final double accelerationY;

    public GrenadeThrowMove(Player user, AnimState animState, double damage, double projectileSpeed) {
        super(user, animState, damage, projectileSpeed);
        // In proporzione all'altezza del personaggio, così la parabola resta uguale a ogni risoluzione
        this.velocityY = user.getHeight() * START_VEL_Y_RATIO;
        this.accelerationY = user.getHeight() * ACCEL_Y_RATIO;
    }

    @Override
    protected Projectile buildProjectile() {
        // Pesce scelto a caso a ogni lancio
        int variant = Math.random() < 0.5 ? 0 : 1;
        double length = user.getHeight() * LENGTH_RATIO * HITBOX_RATIO;
        double thickness = length * GrenadeProjectile.THICKNESS_RATIOS[variant];

        // Parte davanti al personaggio, all'altezza delle mani (35% dell'altezza)
        double spawnX = user.isFacingRight()
            ? user.getPosition().getX() + user.getWidth()
            : user.getPosition().getX() - length;
        double spawnY = user.getPosition().getY() + (user.getHeight() * 0.35) - (thickness / 2.0);

        return new GrenadeProjectile(new Point(spawnX, spawnY), user.isFacingRight(),
                                     projectileSpeed * 1.5, damage, length, thickness, user,
                                     velocityY, accelerationY, variant);
    }
}
