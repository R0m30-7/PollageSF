package pgsf.model;

import pgsf.utils.Point;

/*
 * Montante in salto: il player si stacca da terra, è invulnerabile nei primi
 * istanti e colpisce una volta sola con una hitbox davanti e sopra di sé.
 * Finisce quando ritocca terra: durante la caduta è punibile.
 */
public class RisingMove extends Move {
    private final AnimState animState;
    private final double damage;
    private final double launchMultiplier;   // spinta rispetto al salto normale
    private final double forwardMultiplier;  // avanzamento per tick rispetto alla camminata
    private final long invincibleNs;
    private final long activeStartNs;
    private final long activeEndNs;
    private final long minDurationNs = 150_000_000L; // evita di finire subito prima del decollo
    private boolean launched = false;

    public RisingMove(Player user, AnimState animState, double damage,
                      double launchMultiplier, double forwardMultiplier,
                      long invincibleMs, long activeStartMs, long activeEndMs) {
        super(user);
        this.animState = animState;
        this.damage = damage;
        this.launchMultiplier = launchMultiplier;
        this.forwardMultiplier = forwardMultiplier;
        this.invincibleNs = invincibleMs * 1_000_000L;
        this.activeStartNs = activeStartMs * 1_000_000L;
        this.activeEndNs = activeEndMs * 1_000_000L;
    }

    private long elapsed() { return System.nanoTime() - startTimeNs; }

    @Override
    public void update() {
        if (!launched) {
            launched = true;
            user.launch(user.jumpStrength * launchMultiplier);
        }
        // Avanza solo mentre sale
        if (!user.isGrounded() && user.getVelocityY() < 0) {
            double dx = user.speed * forwardMultiplier;
            user.nudge(user.isFacingRight() ? dx : -dx);
        }
    }

    @Override
    public boolean isFinished() {
        return elapsed() >= minDurationNs && user.isGrounded();
    }

    @Override
    public boolean isInvincible() { return elapsed() < invincibleNs; }

    @Override
    public Hitbox getActiveHitbox() {
        long t = elapsed();
        if (hasHit || t < activeStartNs || t > activeEndNs) return null;

        double w = user.getWidth() * 0.8;
        double h = user.getHeight() * 0.8;
        double x = user.isFacingRight()
            ? user.getPosition().getX() + user.getWidth() * 0.5
            : user.getPosition().getX() + user.getWidth() * 0.5 - w;
        double y = user.getPosition().getY() - user.getHeight() * 0.2;
        return new Hitbox(new Point(x, y), w, h);
    }

    @Override public double getDamage() { return damage; }
    @Override public AnimState getAnimState() { return animState; }
}
