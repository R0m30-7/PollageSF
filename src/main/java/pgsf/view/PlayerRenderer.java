package pgsf.view;

import pgsf.utils.Rect;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Pane;
//import javafx.scene.paint.Color;
//import javafx.scene.shape.Rectangle;
//import pgsf.model.Hitbox;
import pgsf.model.IReadOnlyPlayer;

public class PlayerRenderer {
    // Contenitore (Pane) che terrà il corpo, il pugno e la difesa
    private Pane rootNode;

    // Mappa dove copiare ogni frame delle animazioni per non renderizzarle sgranate
    private java.util.Map<String, Image> frameCache = new java.util.HashMap<>();
    
    // --- Variabili per lo Sprite Animato ---
    private ImageView spriteView;
    private Image atlasImage;
    
    // Variabile per i vari stati per le animazioni
    private pgsf.model.AnimState lastAnimState = null;   //! PERICOLO MVC
    
    // Gestione dell'animazione
    private int currentFrame = 0;
    private long lastFrameTime = 0;
    
    //! Per visualizzare l'hitbox del giocatore
    //private Rectangle hitboxVisual;

    public PlayerRenderer(IReadOnlyPlayer player) {
        rootNode = new Pane(); 
        
        // --- Caricamento dello sprite ---
        try {
            atlasImage = new Image(getClass().getResourceAsStream(player.getAtlasPath()));
            
            spriteView = new ImageView(atlasImage);

            spriteView.setSmooth(false); // Non vogliamo che lo sprite sia sfuocato
        } catch (Exception e) {
            System.out.println("Errore caricamento atlas: " + player.getAtlasPath());
            System.exit(1);
        }
        
        //! Visualizzazione hitbox
        //hitboxVisual = new Rectangle();
        //hitboxVisual.setFill(null);           // Niente riempimento
        //hitboxVisual.setStroke(Color.RED);          // Bordo rosso
        //hitboxVisual.setStrokeWidth(2);      // Spessore del bordo

        // Aggiungiamo tutto al rootNode (lo sprite prende il posto del bodyContainer)
        if (spriteView != null){
            rootNode.getChildren().add(spriteView);
        }
        //rootNode.getChildren().add(hitboxVisual);	//! Visualizzazione hitbox
    }

    public Pane getNode() {
        return rootNode;
    }

    public void render(IReadOnlyPlayer player) {       
        // ==========================================
        // ANIMAZIONE DELLO SPRITE
        // ==========================================
        if (spriteView != null) {
            // Chiediamo al giocatore quale frame usare in questo momento
            pgsf.model.AnimState currentState = player.getCurrentAnimState();
            pgsf.model.AnimData currentData = player.getCurrentAnimData();

            if (currentData != null) {
                // Se ha cambiato animazione (es. da camminata a salto), azzeriamo il frame
                if (currentState != lastAnimState) {
                    currentFrame = 0;
                    lastFrameTime = System.nanoTime();
                    lastAnimState = currentState;
                }

                // Aggiornamento del tempo per scorrere i frame
                long now = System.nanoTime();
                
                // --- Congelamento stun ---
                if (!player.isStunned()) {
                    if (now - lastFrameTime > currentData.speedNs) {
                        if (currentData.loop) {
                            // Ciclo continuo (es. camminata): 0, 1, 2, 0, 1, 2...
                            currentFrame = (currentFrame + 1) % currentData.frameCount;
                        } else {
                            // Animazione singola (es. pugno): si ferma all'ultimo frame
                            currentFrame = Math.min(currentFrame + 1, currentData.frameCount - 1);
                        }
                        lastFrameTime = now;
                    }
                } else {
                    // Aggiorniamo comunque il timer nascosto. Così quando finisce lo stun, 
                    // l'animazione non "salta" in avanti recuperando il tempo perso
                    //! Modificare qui per aggiungere eventuale animazione stun
                    lastFrameTime = now; 
                }

                // Prendiamo dal TextureAtlas le coordinate del frame esatto e la scala
                Rect frameRect = player.getAtlas().getFrame(currentData.row, currentData.startCol, currentFrame);
                double currentScale = player.getRenderScale();
                double scaleX = currentScale * player.getWidthStretch();   // In larghezza può essere allargato

                // Prendiamo l'immagine scalata e ne leggiamo le dimensioni effettive in pixel
                Image croppedFrame = getCroppedFrame(frameRect, scaleX, currentScale);
                spriteView.setImage(croppedFrame);

                double spriteW = croppedFrame.getWidth();
                double spriteH = croppedFrame.getHeight();

                // ==========================================
                // PIVOT VERTICALE (ANCORAGGIO AI PIEDI)
                // ==========================================
                // La posizione dei piedi nel mondo è sempre la base inferiore della hitbox (Y + Altezza).
                // Sottraendo l'altezza del frame corrente (spriteH), i piedi restano piantati a terra
                // e qualsiasi variazione d'altezza dello sprite muove la testa e non i piedi
                double feetY = player.getPosition().getY() + player.getHeight();
                double py = feetY - spriteH - (player.getRenderOffsetY() * currentScale);
                
                // ==========================================
                // PIVOT ORIZZONTALE E FLIP DIREZIONALE
                // ==========================================
                // Calcoliamo la sporgenza posteriore dello sprite rispetto alla hitbox usando il frame Idle (0,0,0)
                Rect baseFrame = player.getAtlas().getFrame(0, 0, 0);
                double baseSpriteW = baseFrame.getWidth() * scaleX;
                double backMargin = ((baseSpriteW - player.getWidth()) / 2.0) + (player.getRenderOffsetX() * scaleX);

                double px;
                if (player.isFacingRight()) {
                    spriteView.setScaleX(1);

                    // Guarda a DESTRA: la schiena (bordo sinistro) resta fissa a sinistra della hitbox,
                    // mentre i frame più larghi (pugni/calci) si estendono in avanti verso destra.
                    px = player.getPosition().getX() - backMargin;
                } else {
                    spriteView.setScaleX(-1);
                    // Guarda a SINISTRA: la schiena (bordo destro dello sprite specchiato) resta fissa a destra della hitbox,
                    // mentre i frame più larghi (pugni/calci) si estendono in avanti verso sinistra senza spostare il corpo
                    px = (player.getPosition().getX() + player.getWidth() + backMargin) - spriteW;
                }
                // Approssimazione delle coordinate per consentire il disegno sullo schermo
                spriteView.setLayoutX(Math.round(px));
                spriteView.setLayoutY(Math.round(py));
            }
        }
        
        //! ==========================================
        //! Mostra hitbox
        //! ==========================================
        //! Recuperiamo la Hitbox fisica reale dal Model
        //Hitbox physBox = player.getBoundingBox();
        
        //! Aggiorniamo il rettangolo rosso per farlo combaciare millimetricamente
        //hitboxVisual.setX(Math.round(physBox.getX()));
        //hitboxVisual.setY(Math.round(physBox.getY()));
        //hitboxVisual.setWidth(physBox.getWidth());
        //hitboxVisual.setHeight(physBox.getHeight());
        
        //! Lo portiamo in primo piano per vederlo sopra lo sprite
        //hitboxVisual.toFront();
    }

    // Metodo helper per renderizzare le texture in HD (Nearest-Neighbor via Software)
    // Con AUTO-TRIM inferiore: rimuove eventuali righe vuote sotto i piedi presenti nello spritesheet
    private Image getCroppedFrame(Rect rect, double scaleX, double scale) {
        // Generiamo chiave univoca (dipendente da posizione di partenza, dimensione del ritaglio e la scala di
        // ingradimento/riduzione) in modo da non dover ricalcolare più volte lo stesso frame, dato che lo salviamo in cache
        String key = (int) rect.getMinX() + "_" + (int) rect.getMinY() + "_"
                   + (int) rect.getWidth() + "_" + (int) rect.getHeight() + "_" + scaleX + "_" + scale;
        
        // Se l'immagine esiste in cache viene restituita, altrimenti viene generata
        return frameCache.computeIfAbsent(key, k -> {
            int minX = (int) rect.getMinX();
            int minY = (int) rect.getMinY();
            // Salvataggio delle dimensioni originali
            int srcW = (int) rect.getWidth();
            int srcH = (int) rect.getHeight();

            javafx.scene.image.PixelReader reader = atlasImage.getPixelReader();
            
            // CERCHIAMO DOVE FINISCONO DAVVERO I PIEDI (Auto-Trim dal basso)
            int effectiveSrcH = srcH;
            for (int y = srcH - 1; y >= 0; y--){
                boolean rowHasOpaquePixel = false;
                for (int x = 0; x < srcW; x++){
                    int argb = reader.getArgb(minX + x, minY + y);
                    int alpha = (argb >> 24) & 0xFF; // Estraiamo il canale Alpha (trasparenza)
                    if (alpha > 0){ 
                        rowHasOpaquePixel = true;
                        break; // Trovato almeno un pixel dei piedi!
                    }
                }
                if (rowHasOpaquePixel){
                    effectiveSrcH = y + 1; // L'altezza reale si ferma esattamente sotto le suole
                    break;
                }
            }

            // Calcolo delle dimensioni finali utilizzando la scala e le dimensioni iniziali
            int dstW = (int) Math.round(srcW * scaleX);
            int dstH = (int) Math.round(effectiveSrcH * scale);
            
            WritableImage scaledImg = new WritableImage(dstW, dstH);    // Allocazione di un buffer grafico vuoto
            javafx.scene.image.PixelWriter writer = scaledImg.getPixelWriter();
            
            // Scaliamo copiando lo stesso pixel più volte (Nearest-Neighbor). Questo itera su ogni pixel dell'immagine finale
            // e fa combaciare la coordinata originale con quella finale dividendo per la scala.
            for (int y = 0; y < dstH; y++) {
                for (int x = 0; x < dstW; x++) {
                    int srcX = (int) (rect.getMinX() + (x / scaleX));
                    int srcY = (int) (rect.getMinY() + (y / scale));
                    writer.setArgb(x, y, reader.getArgb(srcX, srcY));   // Copia del pixel
                }
            }
            return scaledImg;
        });
    }
    
    // Metodo speciale da chiamare quando renderizziamo il personaggio nel Menu
    /* public void setMenuMode() {
        this.hitboxVisual.setVisible(false);
    } */
}