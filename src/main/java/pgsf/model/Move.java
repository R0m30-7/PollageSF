package pgsf.model;

public abstract class Move {

    protected Player user;
    protected long startTimeNs;
    protected boolean hasHit = false; // Serve per non colpire più di una volta

    public Move(Player user) {
        this.user = user;
        this.startTimeNs = System.nanoTime();
    }

    // Il GameModel o il Player chiameranno questo per sapere se l'attacco è finito
    public abstract boolean isFinished();

    // Il GameModel chiamerà questo in handleCombat per farsi dare l'area di danno
    public abstract Hitbox getActiveHitbox();

    public abstract double getDamage();
    
    public abstract AnimState getAnimState();
    
    // Chiamato a ogni tick mentre la mossa è attiva (movimento, spinta, ...)
    public void update() {}

    // True se durante questa fase il player non può essere colpito
    public boolean isInvincible() { return false; }

    public boolean hasHit() { return hasHit; }
    public void setHasHit(boolean hasHit) { this.hasHit = hasHit; }
    
    
}
