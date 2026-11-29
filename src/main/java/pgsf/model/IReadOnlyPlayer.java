package pgsf.model;

import pgsf.utils.Point;

public interface IReadOnlyPlayer {
    Point getPosition();
    double getRenderOffsetX();
    double getRenderOffsetY();
    double getRenderScale();
    // Allargamento orizzontale dello sprite rispetto all'altezza (1.0 = proporzioni originali)
    default double getWidthStretch() { return 1.0; }
    boolean isFacingRight();
    boolean isStunned();
    AnimState getCurrentAnimState();
    AnimData getCurrentAnimData();
    TextureAtlas getAtlas();
    String getAtlasPath();      // usato solo nel costruttore
    Hitbox getBoundingBox();
    int getHealth();
    int getMaxHealth();         // usato da GameView.initPlayers per l'HUD
    String getDisplayName();    // nome del personaggio mostrato nell'HUD
    // Metodi aggiunti per permettere al Renderer di calcolare il Pivot Point
    double getWidth();
    double getHeight();
}