package pgsf.view;

import pgsf.utils.Rect;
import javafx.scene.Node;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import pgsf.model.AnimData;
import pgsf.model.Hitbox;
import pgsf.model.IReadOnlyProjectile;

public class ProjectileRenderer {
    // --- Cache CONDIVISE tra tutti i proiettili ---
    // Ogni colpo crea un nuovo ProjectileRenderer: se ognuno ricaricasse l'atlas
    // e riscalasse i frame, il gioco scatterebbe a ogni sparo.
    // Atlas già caricati (chiave: percorso dell'immagine della skin)
    private static final java.util.Map<String, Image> atlasCache = new java.util.HashMap<>();
    // Frame già ritagliati e scalati (chiave: percorso + rettangolo + scala)
    private static final java.util.Map<String, Image> frameCache = new java.util.HashMap<>();

    // --- Variabili per lo Sprite Animato ---
    private ImageView spriteView;
    private Image atlasImage;
    private String atlasPath;

    // Gestione dell'animazione
    private int currentFrame = 0;
    private long lastFrameTime;
    private AnimData lastAnimData = null; // Per accorgersi del passaggio volo -> impatto

    // --- Proiettili a immagine singola (es. la bottiglia) ---
    // Immagini già ritagliate e ruotate (chiave: percorso + rotazione)
    private static final java.util.Map<String, Image> spriteImageCache = new java.util.HashMap<>();
    private Image spriteImage = null;   // != null => si disegna questa invece dell'atlas

    public ProjectileRenderer(IReadOnlyProjectile projectile) {
        this.spriteView = new ImageView();

        String imagePath = projectile.getSpriteImagePath();
        if (imagePath != null) {
            int rotation = projectile.getSpriteRotation();
            this.spriteImage = spriteImageCache.computeIfAbsent(imagePath + "_" + rotation,
                k -> loadTrimmedRotated(imagePath, rotation));
            this.spriteView.setImage(spriteImage);
            this.spriteView.setPreserveRatio(false);
            this.spriteView.setSmooth(true);    // È una foto, non pixel art
            return;
        }

        this.atlasPath = projectile.getAtlasPath();

        // --- Caricamento dello sprite (dalla cache se già usato) ---
        this.atlasImage = atlasCache.computeIfAbsent(atlasPath, path -> {
            try {
                return new Image(getClass().getResourceAsStream(path));
            } catch (Exception e) {
                System.out.println("Errore caricamento atlas proiettile: " + path);
                return null;
            }
        });

        this.spriteView.setSmooth(false); // Non vogliamo che lo sprite sia sfuocato
        this.lastFrameTime = System.nanoTime();
    }

    public Node getNode() {
        return spriteView;
    }

    public void render(IReadOnlyProjectile projectile, double camX) {
        if (spriteImage != null) {
            renderSpriteImage(projectile, camX);
            return;
        }
        AnimData data = projectile.getAnimData();
        if (atlasImage == null || data == null) return;

        // Se è cambiata animazione (da volo a impatto) si riparte dal primo frame
        long now = System.nanoTime();
        if (data != lastAnimData) {
            currentFrame = 0;
            lastFrameTime = now;
            lastAnimData = data;
        }

        // ==========================================
        // AVANZAMENTO DEI FRAME
        // ==========================================
        if (now - lastFrameTime > data.speedNs) {
            if (data.loop) {
                currentFrame = (currentFrame + 1) % data.frameCount;
            } else {
                currentFrame = Math.min(currentFrame + 1, data.frameCount - 1);
            }
            lastFrameTime = now;
        }

        // Prendiamo dal TextureAtlas le coordinate del frame esatto e la scala
        Rect frameRect = projectile.getAtlas().getFrame(data.row, data.startCol, currentFrame);
        Image croppedFrame = getCroppedFrame(frameRect, projectile.getRenderScale());
        spriteView.setImage(croppedFrame);

        // ==========================================
        // POSIZIONE: SPRITE CENTRATO SULLA HITBOX
        // ==========================================
        // I frame hanno dimensioni diverse: centrandoli sulla hitbox il proiettile non "balla"
        Hitbox box = projectile.getBoundingBox();
        double centerX = box.getX() + box.getWidth() / 2.0;
        double centerY = box.getY() + box.getHeight() / 2.0;

        double px = centerX - croppedFrame.getWidth() / 2.0;
        double py = centerY - croppedFrame.getHeight() / 2.0;

        // Lo sprite nell'atlas va verso destra: se va a sinistra lo specchiamo
        // (scaleX ribalta attorno al centro del nodo, quindi la posizione resta uguale)
        spriteView.setScaleX(projectile.isMovingRight() ? 1 : -1);

        // Applichiamo posizione assoluta e offset telecamera direttamente sul nodo
        spriteView.setLayoutX(Math.round(px - camX));
        spriteView.setLayoutY(Math.round(py));
    }

    // Stesso Nearest-Neighbor via software di PlayerRenderer, ma senza auto-trim
    // dei piedi (il proiettile è centrato, non appoggiato a terra)
    private Image getCroppedFrame(Rect rect, double scale) {
        String key = atlasPath + "_" + (int) rect.getMinX() + "_" + (int) rect.getMinY() + "_"
                   + (int) rect.getWidth() + "_" + (int) rect.getHeight() + "_" + scale;

        return frameCache.computeIfAbsent(key, k -> {
            javafx.scene.image.PixelReader reader = atlasImage.getPixelReader();

            int dstW = Math.max(1, (int) Math.round(rect.getWidth() * scale));
            int dstH = Math.max(1, (int) Math.round(rect.getHeight() * scale));

            WritableImage scaledImg = new WritableImage(dstW, dstH);
            javafx.scene.image.PixelWriter writer = scaledImg.getPixelWriter();

            for (int y = 0; y < dstH; y++) {
                for (int x = 0; x < dstW; x++) {
                    int srcX = (int) (rect.getMinX() + (x / scale));
                    int srcY = (int) (rect.getMinY() + (y / scale));
                    writer.setArgb(x, y, reader.getArgb(srcX, srcY));
                }
            }
            return scaledImg;
        });
    }

    // Immagine singola: la grafica copre la hitbox (che è l'80% della grafica), centrata su di essa
    private void renderSpriteImage(IReadOnlyProjectile projectile, double camX) {
        Hitbox box = projectile.getBoundingBox();
        double w = box.getWidth() / 0.8;
        double h = box.getHeight() / 0.8;
        double px = box.getX() + box.getWidth() / 2.0 - w / 2.0;
        double py = box.getY() + box.getHeight() / 2.0 - h / 2.0;

        spriteView.setFitWidth(w);
        spriteView.setFitHeight(h);
        // L'immagine ruotata punta verso destra: se va a sinistra la specchiamo
        spriteView.setScaleX(projectile.isMovingRight() ? 1 : -1);
        spriteView.setLayoutX(Math.round(px - camX));
        spriteView.setLayoutY(Math.round(py));
    }

    // Carica l'immagine, toglie i bordi trasparenti e la ruota (multipli di 90 gradi, senso orario)
    private static Image loadTrimmedRotated(String path, int rotationDegrees) {
        Image src;
        try {
            src = new Image(ProjectileRenderer.class.getResourceAsStream(path));
        } catch (Exception e) {
            System.out.println("Errore caricamento immagine proiettile: " + path);
            return null;
        }
        javafx.scene.image.PixelReader reader = src.getPixelReader();
        int w = (int) src.getWidth(), h = (int) src.getHeight();

        // Ritaglio: rettangolo minimo che contiene i pixel non trasparenti
        int minX = w, minY = h, maxX = -1, maxY = -1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (((reader.getArgb(x, y) >>> 24) & 0xFF) > 20) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }
        if (maxX < 0) { minX = 0; minY = 0; maxX = w - 1; maxY = h - 1; }
        int cw = maxX - minX + 1, ch = maxY - minY + 1;

        int turns = ((rotationDegrees / 90) % 4 + 4) % 4;
        int dstW = (turns % 2 == 0) ? cw : ch;
        int dstH = (turns % 2 == 0) ? ch : cw;
        WritableImage out = new WritableImage(dstW, dstH);
        javafx.scene.image.PixelWriter writer = out.getPixelWriter();

        for (int y = 0; y < ch; y++) {
            for (int x = 0; x < cw; x++) {
                int argb = reader.getArgb(minX + x, minY + y);
                int dx, dy;
                switch (turns) {
                    case 1:  dx = ch - 1 - y; dy = x;          break;  //  90° orario
                    case 2:  dx = cw - 1 - x; dy = ch - 1 - y; break;  // 180°
                    case 3:  dx = y;          dy = cw - 1 - x; break;  // 270° orario
                    default: dx = x;          dy = y;
                }
                writer.setArgb(dx, dy, argb);
            }
        }
        return out;
    }
}
