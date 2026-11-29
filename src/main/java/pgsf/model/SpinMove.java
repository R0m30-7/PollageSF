package pgsf.model;

import pgsf.utils.Point;

/*
 * Calcio rotante: il player avanza per una durata fissa e può colpire
 * più volte, con una pausa minima tra un colpo e l'altro.
 */
public class SpinMove extends Move {
    private final AnimState animState;
    private final double damagePerHit;
    private final int maxHits;
    private final double forwardMultiplier;
    private final long startupNs;
    private final long durationNs;
    private final long hitIntervalNs;

    private int hitsDone = 0;
    private long lastHitNs = 0;

    public SpinMove(Player user, AnimState animState, double damagePerHit, int maxHits,
                    double forwardMultiplier, long startupMs, long durationMs, long hitIntervalMs) {
        super(user);
        this.animState = animState;
        this.damagePerHit = damagePerHit;
        this.maxHits = maxHits;
        this.forwardMultiplier = forwardMultiplier;
        this.startupNs = startupMs * 1_000_000L;
        this.durationNs = durationMs * 1_000_000L;
        this.hitIntervalNs = hitIntervalMs * 1_000_000L;
    }

    private long elapsed() { return System.nanoTime() - startTimeNs; }

    @Override
    public void update() {
        long t = elapsed();
        if (t >= startupNs && t < durationNs) {
            double dx = user.speed * forwardMultiplier;
            user.nudge(user.isFacingRight() ? dx : -dx);
        }
    }

    @Override
    public boolean isFinished() { return elapsed() >= durationNs; }

    @Override
    public Hitbox getActiveHitbox() {
        long now = System.nanoTime();
        if (elapsed() < startupNs || hitsDone >= maxHits) return null;
        if (hitsDone > 0 && now - lastHitNs < hitIntervalNs) return null;

        // Hitbox su entrambi i lati: la gamba gira tutto attorno
        double reach = user.getWidth() * 0.6;
        double x = user.getPosition().getX() - reach;
        double y = user.getPosition().getY() + user.getHeight() * 0.15;
        return new Hitbox(new Point(x, y), user.getWidth() + reach * 2, user.getHeight() * 0.35);
    }

    // GameModel chiama setHasHit(true) a ogni colpo: qui significa "un colpo in più"
    @Override
    public void setHasHit(boolean hit) {
        if (hit) {
            hitsDone++;
            lastHitNs = System.nanoTime();
        }
        this.hasHit = hitsDone >= maxHits;
    }

    @Override public double getDamage() { return damagePerHit; }
    @Override public AnimState getAnimState() { return animState; }
}
