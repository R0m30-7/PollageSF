package pgsf.model;

import pgsf.utils.Point;

public interface IReadOnlyProjectile {
    Point getPosition();
    Hitbox getBoundingBox();
    boolean isMovingRight();

    // --- Dati per la grafica (letti dalla View) ---
    AnimData getAnimData();     // Riga/colonna/frame dell'animazione in volo
    TextureAtlas getAtlas();    // Atlas del giocatore che ha sparato
    String getAtlasPath();      // Immagine (skin) del giocatore che ha sparato
    double getRenderScale();    // Scala della pixelart, la stessa del giocatore

    // Proiettili disegnati con una singola immagine invece che con l'atlas (es. la bottiglia).
    // null = si usa l'animazione dell'atlas come per l'hadouken
    default String getSpriteImagePath() { return null; }
    // Rotazione dell'immagine in gradi (senso orario) prima di disegnarla
    default int getSpriteRotation() { return 0; }
}
