/*
 * Contiene il game loop e chiama gli update
 */
package pgsf.controller;
import java.util.ArrayList;
import java.util.List;

import javafx.scene.control.Label;
import javafx.animation.AnimationTimer;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import pgsf.model.CharacterFactory;
import pgsf.model.GameModel;
import pgsf.scenes.PlayScene;
import pgsf.utils.GameConfig;
import pgsf.utils.Point;
import pgsf.view.GameView;
import javafx.scene.effect.DropShadow;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.TilePane;
import javafx.scene.control.ScrollPane;

public class GameController {
    private GameModel model;
    private GameView view;
    private InputManager inputManager;
    private Stage stage;
    private Scene scene;
    
    // --- Stati di avvio del gioco ---
    private boolean waitingForControllers = true;	// Finchè è true il gioco rimane in pausa
    private boolean waitingForMapSelection = false;
    
    // --- Menu connessione ---
    private VBox connectionMenu;
    private Label p1Label;
    private Label p2Label;
    // --- Menu disconnessione ---
    private boolean isDisconnected = false;
    private VBox disconnectMenu;
    private int numPlayers;

    // Variabili del timer delle animazioni
    private long lastTime;        
    private double physicsAccumulator = 0.0;
    private double renderAccumulator = 0.0;
           
    // Variabili per il contatore FPS a schermo
    private long lastFpsTime = 0;
    private int framesRendered = 0;
    
    // Scelta dei personaggi
    private boolean waitingForCharacterSelection = false;
    private StackPane charSelectionMenu;
    private TilePane charsContainer; 
    private ScrollPane charScrollPane;
    private List<VBox> charNodes = new ArrayList<>();
    private List<CharacterData> availableCharacters = new ArrayList<>();    // Lista dei personaggi
    
    // --- NUOVE VARIABILI PER LE ANIMAZIONI DI PREVIEW ---
    private javafx.scene.layout.Pane previewLayer;
    private pgsf.model.Player p1Preview;
    private pgsf.model.Player p2Preview;
    private pgsf.view.PlayerRenderer p1PreviewRenderer;
    private pgsf.view.PlayerRenderer p2PreviewRenderer;
    private int lastP1Index = -1;
    private int lastP2Index = -1;
    private double lastPreviewScale = -1.0;
    
    // Posizioni e conferme dei cursori
    private int p1CharIndex = 0;
    private int p2CharIndex = 0;
    private boolean p1Confirmed = false;
    private boolean p2Confirmed = false;
    
    // Timer per lo scorrimento indipendente
    private long lastCharInputTimeP1 = 0;
    private long lastCharInputTimeP2 = 0;
    
    // Memoria dei tasti premuti
    private boolean wasConfirmP1Pressed = false;
    private boolean wasCancelP1Pressed = false;
    private boolean wasConfirmP2Pressed = false;
    private boolean wasCancelP2Pressed = false;

    // Variabili per le Skin
    private int p1SkinIndex = 0;
    private int p2SkinIndex = 0;
    private int lastP1SkinIndex = 0;
    private int lastP2SkinIndex = 0;
    private boolean wasL1P1Pressed = false, wasR1P1Pressed = false;
    private boolean wasL1P2Pressed = false, wasR1P2Pressed = false;
    private Label skinInstructionLabel;
    
    // --- Scelta della mappa ---
    private VBox mapSelectionMenu;
    private TilePane mapsContainer;                     // Contenitore orizzontale per le mappe
    private ScrollPane mapScrollPane;                   // Telecamera scorrevole per mostrare tutte le mappe
    private List<VBox> mapNodes = new ArrayList<>();    // Lista dei quadretti visivi
    private int currentMapIndex = 0;
    private List<MapData> availableMaps = new ArrayList<>();
    
    // Struttura dati per le mappe
    public static class MapData {
        public String displayName;
        public String imagePath;
        public double groundLevelRatio;
        
        public MapData(String displayName, String imagePath, double groundLevelRatio) {
            this.displayName = displayName;
            this.imagePath = imagePath;
            this.groundLevelRatio = groundLevelRatio;
        }
    }
    
    // --- Menu pausa ---
    private boolean isPaused = false;
    private VBox pauseMenu;
    private boolean isP1Pause;
    private boolean isP2Pause;
    private  boolean wasP1Pause = false;
    private boolean wasP2Pause = false;
    
    // Variabili per la navigazione dei menu tramite controller
    private List<Button> pauseButtons = new ArrayList<>();
    private int currentPauseIndex = 0;
    private long lastMenuInputTime = 0;
    private boolean wasConfirmPressed = false;
    
    // Variabili per il Game Over
    private boolean isVictoryScreenActive = false;
    private long victoryStartTime = 0;
    private boolean canSkipVictory = false;
    
    private AnimationTimer gameLoop;
    private Label fpsLabel;

    // Eventuali variabili per suoni
    private String menuOSTPath = "/Sounds/BG/Street_Fighter_II_SNES-Player_Select.wav";
    private String cursor = "cursor";    // Suono scorrimento cursore
    private String confirm = "confirm";  // Suono conferma bottone

    public GameController(Stage stage) {
        this.stage = stage;
        this.view = new GameView();
        this.model = new GameModel(view.getBgWidth(), view.getBgHeight());
        this.inputManager = InputManager.getInstance();
        this.inputManager.attachKeyboard(stage); // Abilita il gioco da tastiera
        
        availableCharacters.add(new CharacterData("Ryu", "/Sprites/ryuPFP.png", pgsf.model.Ryu::new));
        availableCharacters.add(new CharacterData("Ken", "/Sprites/kenPFP.png", pgsf.model.Ken::new));
        availableCharacters.add(new CharacterData("paolo", "/Sprites/ryuPFP.png", pgsf.model.paolo::new));
        availableCharacters.add(new CharacterData("Giulio", "/Sprites/ryuPFP.png", pgsf.model.Giulio::new));
        availableCharacters.add(new CharacterData("Andrea", "/Sprites/ryuPFP.png", pgsf.model.Andrea::new));

        // Caricamento delle mappe in memoria
        availableMaps.add(new MapData("Fight Club", "/Arenas/fightClub.jpeg", 0.72));
        availableMaps.add(new MapData("UniPG", "/Arenas/uni.jpeg", 0.9));
        availableMaps.add(new MapData("Dragon City", "/Arenas/trainYourDragon.png", 0.9));
        availableMaps.add(new MapData("Koloxtol", "/Arenas/villaggioRurale.jpeg", 0.9));
        availableMaps.add(new MapData("Paradise & Hell", "/Arenas/doubleSide.png", 0.815));
        availableMaps.add(new MapData("Rifugio dell'amicizia", "/Arenas/broBase.jpeg", 0.83));
        availableMaps.add(new MapData("Villaggio incantato", "/Arenas/cherryVillage.jpeg", 0.9));
        availableMaps.add(new MapData("Mini Rifugio", "/Arenas/villaggioPiccolo.jpeg", 0.9));
        availableMaps.add(new MapData("Panicale Fallout", "/Arenas/panicale_fallout.png", 0.9));
    }

    public void startGame() {
    	// Creazione del contenitore a strati per contenere anche il menu
    	StackPane mainRoot = new StackPane();
    	
    	// Aggiunta del gioco in sfondo e lo sfuochiamo
    	mainRoot.getChildren().add(view.getRoot());
    	
    	// Creazione del menu da aggiungere sopra al gioco
    	createConnectionMenu();
    	mainRoot.getChildren().add(connectionMenu);
    		
    	// Creazione del menu per la scelta del personaggio
    	createCharacterSelectionMenu();
    	mainRoot.getChildren().add(charSelectionMenu);
    	
    	// Creiamo e aggiungiamo il menu delle mappe (nascosto)
    	createMapSelectionMenu();
    	mainRoot.getChildren().add(mapSelectionMenu);
    	
    	// AGGIUNGIAMO ANCHE IL MENU DI PAUSA AL PANINO (nascosto)
        createPauseMenu();
        mainRoot.getChildren().add(pauseMenu);
        
        // Menu di disconnessione
        createDisconnectMenu();
        mainRoot.getChildren().add(disconnectMenu);
    	
    	// Creazione dell'etichetta degli FPS in alto a destra
        fpsLabel = new Label("FPS:");
        fpsLabel.setStyle("-fx-font-size: 20px; -fx-text-fill: limegreen; -fx-font-weight: bold; -fx-effect: dropshadow(gaussian, black, 2, 1.0, 0, 0);");
        StackPane.setAlignment(fpsLabel, Pos.TOP_RIGHT);
        StackPane.setMargin(fpsLabel, new javafx.geometry.Insets(10, 20, 10, 10)); 
        
        // Lo mostriamo solo se il giocatore ha messo la spunta
        fpsLabel.setVisible(pgsf.utils.Settings.getInstance().isShowFps());
        mainRoot.getChildren().add(fpsLabel);
    	
    	// Passiamo a PlayScene la root con i livelli
        PlayScene playScene = new PlayScene();
        // Chiediamo a PlayScene di creare la scena passandole il root della nostra View
        scene = playScene.getScene(mainRoot);
        
        // Diciamo allo ScrollPane di essere sempre alto esattamente il 65% (0.65) dell'altezza della finestra
        mapScrollPane.prefHeightProperty().bind(scene.heightProperty().multiply(0.65));
        
        // --- ASCOLTATORI DI RIDIMENSIONAMENTO ---
        //! Serve per far funzionare il ridimensionamento delle finestre a schermo intero
        // Se l'utente allarga o stringe la finestra...
        scene.widthProperty().addListener((obs, oldVal, newVal) -> {
            double newW = newVal.doubleValue();
            double currentH = scene.getHeight(); // Prendiamo l'altezza attuale
            
            // Prima aggiorniamo la view così calcola lo zoom
            view.updateWindowSize(newW, currentH);
            
            // Diciamo poi al Model di aggiornare i limiti passando il nuovo bgWidth della View
            model.updateWindowSize(newW, currentH, view.getBgWidth(), view.getScale());
        });

        // Se l'utente alza o abbassa la finestra...
        scene.heightProperty().addListener((obs, oldVal, newVal) -> {
            double currentW = scene.getWidth(); // Prendiamo la larghezza attuale
            double newH = newVal.doubleValue();
            
            // Prima aggiorniamo la view così calcola lo zoom
            view.updateWindowSize(currentW, newH);
            
            // Diciamo poi al Model di aggiornare i limiti passando il nuovo bgWidth della View
            model.updateWindowSize(currentW, newH, view.getBgWidth(), view.getScale());	
        });
       

        // Impostiamo la finestra e avviamo il gioco
        stage.setTitle(GameConfig.GAME_TITLE_STRING);
        stage.setScene(scene);
        stage.show();
        
        // --- Schermata iniziale pulita ---
        // Nascondiamo HUD e Giocatori:
        view.setGameElementsVisible(false);
        
        double startW = pgsf.utils.Settings.getInstance().getWindowWidth();
        double startH = pgsf.utils.Settings.getInstance().getWindowHeight();
        // Imposto uno sfondo per la schermata di connessione dei controller
        view.changeBackground("/MenuBackgrounds/ConnectionMenu.png", startW, startH);
        pgsf.utils.SoundManager.getInstance().playBgm(menuOSTPath);
        startGameLoop();
    }

    private void startGameLoop() {
        lastTime = System.nanoTime();
        resetAccumulators();
        
        // Variabili per il contatore FPS a schermo
        lastFpsTime = 0;
        framesRendered = 0;

        gameLoop = new AnimationTimer() {
            @Override
            public void handle(long now) {
                long frameTime = now - lastTime;
                lastTime = now;

                if(handleControllerDisconnection()){
                    // Resettiamo gli accumulatori di fisica e render per "congelare" l'arena
                    resetAccumulators();
                    return; // Interrompe l'esecuzione del frame qui. Il gioco è in pausa (fa ripartire l'handle da capo)
                }
                
                // --- Contatore FPS a schermo ---
                updateFpsCounter(now);
                
                // Logica di aggiornamento
                if (waitingForControllers) {
                    handleWaitingForControllersState();
                    resetAccumulators();

                } else if (waitingForCharacterSelection) {
                    handleCharacterSelectionState();
                    resetAccumulators();

                } else if (waitingForMapSelection) {
                    handleMapSelectionState();
                    resetAccumulators();

                } else {
                	handleGameplayState(frameTime);
	            }
            }
        };
        gameLoop.start();
    }

    // --- Menu che chiede di connettere i controller, quello prima di entrare in game ---
    private void createConnectionMenu() {
        connectionMenu = new VBox(20); 
        connectionMenu.setAlignment(Pos.CENTER);
        connectionMenu.setStyle("-fx-background-color: rgba(0, 0, 0, 0.6);");

        Label title = new Label("Connettere i controller o usare la tastiera\n(pad: X/A  -  tastiera: SPAZIO per WASD, NUMPAD 0 per le frecce)");
        title.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        title.setStyle("-fx-font-size: 40px; -fx-text-fill: white; -fx-font-weight: bold;");

        p1Label = new Label("Giocatore 1: IN ATTESA");
        p1Label.setStyle("-fx-font-size: 24px; -fx-text-fill: yellow;");

        p2Label = new Label("Giocatore 2: IN ATTESA");
        p2Label.setStyle("-fx-font-size: 24px; -fx-text-fill: yellow;");

        // --- LEGGIAMO LE IMPOSTAZIONI ---
        int numPlayers = pgsf.utils.Settings.getInstance().getNumberOfPlayers();
        
        // Se c'è un solo giocatore, il Giocatore 2 diventa la CPU (o comunque non serve il controller)
        if (numPlayers == 1) {
            p2Label.setText("Giocatore 2: CPU (nessun controller richiesto)");
            p2Label.setStyle("-fx-font-size: 24px; -fx-text-fill: gray;"); // Lo facciamo grigio per far capire che è disabilitato
        }
        
        // --- Bottone torna al menu ---
        Button backToMenuBtn = new Button("Menu Principale");
        backToMenuBtn.setStyle("-fx-font-size: 18px; -fx-padding: 10 20; -fx-cursor: hand; -fx-background-color: darkred; -fx-text-fill: white;");
        
        backToMenuBtn.setOnAction(e -> {
            // Fermiamo il loop per evitare che il gioco continui a girare in background
            if (gameLoop != null) {
                gameLoop.stop();
            }
            
            // Creiamo una nuova istanza del MainMenuScene
            pgsf.scenes.MainMenuScene mainMenu = new pgsf.scenes.MainMenuScene();
            
            // Impostiamo il titolo e ricarichiamo la scena
            stage.setTitle("Main Menu");
            stage.setScene(mainMenu.getScenaMenu(stage));
            
            // Manteniamo le impostazioni di fullscreen
            pgsf.utils.FullscreenHelper.apply(stage, pgsf.utils.Settings.getInstance().isFullscreen());
        });

        connectionMenu.getChildren().addAll(title, p1Label, p2Label, backToMenuBtn);
    }
    
    // --- CHIUSURA DEL MENU CHE CHIEDE DI CONNETTERE I CONTROLLER ---
    private void closeConnectionMenu() {
        waitingForControllers = false;		
        connectionMenu.setVisible(false);	
        
        view.getRoot().setEffect(null);
        
        view.changeBackground("/MenuBackgrounds/characterSelectionMenu.png", scene.getWidth(), scene.getHeight());
        
        // Diciamo al gioco di memorizzare che stiamo già premendo il tasto, 
        // così aspetterà che lo rilasciamo prima di cliccare la mappa
        wasConfirmP1Pressed = inputManager.isJumpButtonPressed(1);
        wasConfirmP2Pressed = inputManager.isJumpButtonPressed(2);
        
        // Passiamo allo stato Scelta Personaggi
        waitingForCharacterSelection = true;
        charSelectionMenu.setVisible(true);
        p1CharIndex = 0;
        p2CharIndex = 0;
        p1Confirmed = false;
        p2Confirmed = false;
        updateCharacterSelectionUI();
    }
    
    // --- COSTRUZIONE MENU PERSONAGGI ---
    private void createCharacterSelectionMenu() {
    	// Il contenitore centrale sarà charContent
    	VBox charContent = new VBox(30);
    	charContent.setAlignment(Pos.CENTER);
    	
    	Label title = new Label("SCEGLI IL TUO LOTTATORE");
    	title.setStyle("-fx-font-size: 50px; -fx-text-fill: white; -fx-font-weight: bold;");
    	
    	charsContainer = new TilePane();
        charsContainer.setAlignment(Pos.CENTER);
        charsContainer.setHgap(30); 
        charsContainer.setVgap(30); 
        charsContainer.setPrefColumns(4); 
        charsContainer.setMaxWidth(800);

        charNodes.clear(); 

        for (CharacterData c : availableCharacters) {
            VBox singleCharBox = createCharacterCard(c);
            charNodes.add(singleCharBox); 
            charsContainer.getChildren().add(singleCharBox);
        }

        StackPane gridCenterer = new StackPane(charsContainer);
        gridCenterer.setAlignment(Pos.CENTER);

        charScrollPane = new ScrollPane(gridCenterer);
        charScrollPane.setFitToWidth(true); 
        charScrollPane.setStyle("-fx-background: transparent; -fx-background-color: transparent;"); 
        charScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER); 
        charScrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER); 

        Label instructions = new Label("Levetta: Scegli | [X] Conferma | [O] Annulla");
        instructions.setStyle("-fx-font-size: 20px; -fx-text-fill: lightgray;");

        // Nuova etichetta a scomparsa per i colori
        skinInstructionLabel = new Label("[L1] ◀ CAMBIA COLORE ▶ [R1]");
        skinInstructionLabel.setStyle("-fx-font-size: 22px; -fx-text-fill: yellow; -fx-font-weight: bold;");
        skinInstructionLabel.setVisible(false);

        // --- FINE DELLA COSTRUZIONE DELLA GRIGLIA ---
        // Aggiungiamo i vari pezzi (titolo, griglia, istruzioni, skinInstructionLabel) al contenitore in colonna
        charContent.getChildren().addAll(title, charScrollPane, instructions, skinInstructionLabel);

        // Creiamo un livello trasparente (Pane vuoto) per appoggiare i personaggi liberi animati
        previewLayer = new javafx.scene.layout.Pane();
        previewLayer.setMouseTransparent(true); // Fondamentale per evitare che i click vengano bloccati dall'invisibilità

        // Ricreiamo il VERO menu principale come "Panino" (StackPane)
        charSelectionMenu = new StackPane();
        charSelectionMenu.setStyle("-fx-background-color: rgba(0, 0, 0, 0);"); 
        charSelectionMenu.setVisible(false);
        
        // Mettiamo il contenuto al centro e il livello dei lottatori SOPRA a tutto
        charSelectionMenu.getChildren().addAll(charContent, previewLayer);
    }

    // --- AGGIORNAMENTO GRAFICO DEI CURSORI ---
    private void updateCharacterSelectionUI() {
        for (int i = 0; i < charNodes.size(); i++) {
            VBox node = charNodes.get(i);
            StackPane imageContainer = (StackPane) node.getChildren().get(0);
            
            javafx.scene.shape.Rectangle border = (javafx.scene.shape.Rectangle) imageContainer.getChildren().get(0);
            Label p1Lbl = (Label) imageContainer.getChildren().get(2);
            Label p2Lbl = (Label) imageContainer.getChildren().get(3);
            
            // Resettiamo tutto
            p1Lbl.setVisible(false);
            p2Lbl.setVisible(false);
            border.setStroke(Color.TRANSPARENT);
            border.setEffect(null);

            boolean isP1Here = (i == p1CharIndex);
            boolean isP2Here = (i == p2CharIndex && pgsf.utils.Settings.getInstance().getNumberOfPlayers() == 2);

            if (isP1Here) {
                p1Lbl.setVisible(true);
                // Se è confermato diventa luminosissimo, altrimenti colore standard
                p1Lbl.setStyle(p1Confirmed ? "-fx-background-color: #ff5555; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 2 5;" 
                                           : "-fx-background-color: darkred; -fx-text-fill: gray; -fx-font-weight: bold; -fx-padding: 2 5;");
                border.setStroke(Color.RED);
                if(p1Confirmed) border.setEffect(new DropShadow(20, Color.RED));
            }

            if (isP2Here) {
                p2Lbl.setVisible(true);
                p2Lbl.setStyle(p2Confirmed ? "-fx-background-color: #5555ff; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 2 5;" 
                                           : "-fx-background-color: darkblue; -fx-text-fill: gray; -fx-font-weight: bold; -fx-padding: 2 5;");
                
                // Se sono sullo stesso quadrato sovrascriviamo il bordo con un colore misto (Viola)
                border.setStroke(isP1Here ? Color.PURPLE : Color.BLUE);
                if(p2Confirmed) border.setEffect(new DropShadow(20, isP1Here ? Color.PURPLE : Color.BLUE));
            }
        }
    }
    
    // --- CHIUSURA MENU PERSONAGGI -> PASSA ALLE MAPPE ---
    private void closeCharacterSelectionMenu() {
        waitingForCharacterSelection = false;
        charSelectionMenu.setVisible(false);
        
        wasConfirmPressed = inputManager.isJumpButtonPressed(1); // Per evitare di cliccare subito la mappa

        waitingForMapSelection = true;
        mapSelectionMenu.setVisible(true);
        currentMapIndex = 0;
        updateMapSelectionUI();
        updateBackgroundPreview();
    }
    
    // --- Menu disconnessione ---
    private void createDisconnectMenu() {
        disconnectMenu = new VBox(20);
        disconnectMenu.setAlignment(Pos.CENTER);
        disconnectMenu.setStyle("-fx-background-color: rgba(150, 0, 0, 0.85);"); // Sfondo rosso scuro emergenza
        disconnectMenu.setVisible(false);

        Label title = new Label("Controller scollegato");
        title.setStyle("-fx-font-size: 50px; -fx-text-fill: white; -fx-font-weight: bold;");

        // Aggiorniamo le istruzioni
        Label subTitle = new Label("Ricollegare il controller premendo [X / A] (o SPAZIO / NUMPAD 0 da tastiera) per riprendere la partita.");
        subTitle.setStyle("-fx-font-size: 24px; -fx-text-fill: yellow;");

        // Mostra solo il bottone per tornare al menu
        Button backToMenuBtn = new Button("Torna al Menu Principale");
        backToMenuBtn.setStyle("-fx-font-size: 20px; -fx-padding: 10 20; -fx-cursor: hand; -fx-background-color: darkred; -fx-text-fill: white;");
        backToMenuBtn.setOnAction(e -> {
            if (gameLoop != null) gameLoop.stop();
            pgsf.utils.SoundManager.getInstance().playBgm(menuOSTPath);
            pgsf.scenes.MainMenuScene mainMenu = new pgsf.scenes.MainMenuScene();
            stage.setTitle("Main Menu");
            stage.setScene(mainMenu.getScenaMenu(stage));
            pgsf.utils.FullscreenHelper.apply(stage, pgsf.utils.Settings.getInstance().isFullscreen());
        });

        // Niente più resumeBtn qui
        disconnectMenu.getChildren().addAll(title, subTitle, backToMenuBtn);
    }
    
    // --- Costruzione del menu per la scelta della mappa ---
    private void createMapSelectionMenu() {
        mapSelectionMenu = new VBox(40);
        mapSelectionMenu.setAlignment(Pos.CENTER);
        mapSelectionMenu.setStyle("-fx-background-color: rgba(0, 0, 0, 0.85);"); 
        mapSelectionMenu.setVisible(false);

        Label title = new Label("SELEZIONARE L'ARENA");
        title.setStyle("-fx-font-size: 50px; -fx-text-fill: white; -fx-font-weight: bold;");

        // --- LA GRIGLIA ---
        mapsContainer = new TilePane();
        mapsContainer.setAlignment(Pos.CENTER);
        mapsContainer.setHgap(40); 
        mapsContainer.setVgap(40); 
        mapsContainer.setPrefColumns(3); 
        mapsContainer.setMaxWidth(1200);
        // Aggiunge un po' di padding per non tagliare l'evidenziazione gialla
        mapsContainer.setPadding(new javafx.geometry.Insets(40, 0, 30, 0));
        
        mapNodes.clear();

        for (MapData map : availableMaps) {
            VBox singleMapBox = createMapCard(map);
            mapNodes.add(singleMapBox); 
            mapsContainer.getChildren().add(singleMapBox);
        }
        
        // Creiamo un contenitore elastico che centra automaticamente la griglia al suo interno
        StackPane gridCenterer = new StackPane(mapsContainer);
        gridCenterer.setAlignment(Pos.CENTER);

        // --- IL PANNELLO SCORREVOLE (SCROLLPANE) ---
        mapScrollPane = new ScrollPane(gridCenterer);
        mapScrollPane.setFitToWidth(true); // Fondamentale per far funzionare il TilePane
        mapScrollPane.setStyle("-fx-background: transparent; -fx-background-color: transparent;"); // Sfondo invisibile
        mapScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER); // Nascondiamo la barra orizzontale
        mapScrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER); // Nascondiamo la barra verticale

        Label instructions = new Label("⬅ ➡ Scorri | ⬆ ⬇ Salta Riga | X Conferma");
        instructions.setStyle("-fx-font-size: 20px; -fx-text-fill: lightgray; -fx-text-alignment: center;");

        // AGGIUNGIAMO LO SCROLLPANE AL POSTO DEL MAPSCONTAINER
        mapSelectionMenu.getChildren().addAll(title, mapScrollPane, instructions);
    }
    
    private void updateMapSelectionUI() {
        for (int i = 0; i < mapNodes.size(); i++) {
            VBox node = mapNodes.get(i);
            Label nameLabel = (Label) node.getChildren().get(1); 
            
            if (i == currentMapIndex) {
                node.setScaleX(1.15);
                node.setScaleY(1.15);
                node.setEffect(new DropShadow(30, Color.YELLOW));
                nameLabel.setStyle("-fx-font-size: 26px; -fx-text-fill: yellow; -fx-font-weight: bold;");
                
                // --- INSEGUIMENTO AUTOMATICO DELLA TELECAMERA ---
                if (mapScrollPane != null) {
                    double contentHeight = mapsContainer.getBoundsInLocal().getHeight();
                    double viewportHeight = mapScrollPane.getViewportBounds().getHeight();
                    
                    if (contentHeight > viewportHeight) {
                        // Calcoliamo dove si trova il centro della mappa selezionata rispetto all'altezza totale
                        double nodeY = node.getBoundsInParent().getCenterY();
                        double targetScroll = (nodeY - (viewportHeight / 2)) / (contentHeight - viewportHeight);
                        
                        // Assicuriamoci che lo scroll non vada fuori dai limiti (tra 0.0 e 1.0)
                        mapScrollPane.setVvalue(Math.max(0.0, Math.min(1.0, targetScroll)));
                    }
                }
                
            } else {
                node.setScaleX(1.0);
                node.setScaleY(1.0);
                node.setEffect(null);
                nameLabel.setStyle("-fx-font-size: 24px; -fx-text-fill: white; -fx-font-weight: bold;");
            }
        }
    }
    
    private void updateBackgroundPreview() {
    	MapData currentMap = availableMaps.get(currentMapIndex);
    	view.changeBackground(currentMap.imagePath, scene.getWidth(), scene.getHeight());
    }

    private void confirmMapSelection() {
        pgsf.utils.SoundManager.getInstance().playUiSfx(confirm);
        waitingForMapSelection = false;
        mapSelectionMenu.setVisible(false);
        view.getRoot().setEffect(null);
        
        // ========================================================
        // --- SPAWN DEI PERSONAGGI SCELTI DAL MENU ---
        // ========================================================
        CharacterFactory factoryP1 = availableCharacters.get(p1CharIndex).factory;
        CharacterFactory factoryP2 = availableCharacters.get(p2CharIndex).factory;
        
        // Chiediamo al Model di spawnarli
        model.spawnPlayers(factoryP1, factoryP2, p1SkinIndex, p2SkinIndex);

        // Inizializziamo la grafica per i nuovi oggetti Player creati
        view.initPlayers(model.getPlayer1(), model.getPlayer2());
        
        // ========================================================

        // Diciamo alla view quanto è grande lo schermo, così posiziona l'HUD
        view.updateWindowSize(scene.getWidth(), scene.getHeight());
        
        // --- Mostriamo HUD e giocatori ---
        view.setGameElementsVisible(true);

        // Diciamo alla View di caricare e disegnare lo sfondo scelto
        MapData selectedMap = availableMaps.get(currentMapIndex);
        
        // FONDAMENTALE: Diciamo al motore fisico di aggiornare la larghezza
        // del mondo (muri invisibili) in base all'immagine appena caricata
        model.updateWindowSize(scene.getWidth(), scene.getHeight(), view.getBgWidth(), view.getScale());
        
        // --- Informiamo il motore fisico della presenza del pavimento ---
        model.setGroundLevelRatio(selectedMap.groundLevelRatio);
    }
    
    // --- MENU DI PAUSA IN GIOCO ---
    private void createPauseMenu() {
        pauseMenu = new VBox(20);
        pauseMenu.setAlignment(Pos.CENTER);
        pauseMenu.setStyle("-fx-background-color: rgba(0, 0, 0, 0.7);"); // Sfondo scuro trasparente
        pauseMenu.setVisible(false); // Inizialmente è nascosto!

        Label title = new Label("PAUSA");
        title.setStyle("-fx-font-size: 50px; -fx-text-fill: white; -fx-font-weight: bold;");

        Button resumeBtn = new Button("Riprendi Gioco");
        resumeBtn.setStyle("-fx-font-size: 20px; -fx-padding: 10 20; -fx-cursor: hand;");
        resumeBtn.setOnAction(e -> togglePause()); // Cliccarlo toglie la pausa

        Button backToMenuBtn = new Button("Torna al Menu");
        backToMenuBtn.setStyle("-fx-font-size: 20px; -fx-padding: 10 20; -fx-cursor: hand; -fx-background-color: darkred; -fx-text-fill: white;");
        backToMenuBtn.setOnAction(e -> {
            if (gameLoop != null) gameLoop.stop();
            pgsf.utils.SoundManager.getInstance().playBgm(menuOSTPath);
            pgsf.scenes.MainMenuScene mainMenu = new pgsf.scenes.MainMenuScene();
            stage.setTitle("Main Menu");
            stage.setScene(mainMenu.getScenaMenu(stage));
            pgsf.utils.FullscreenHelper.apply(stage, pgsf.utils.Settings.getInstance().isFullscreen());
        });

        Button quitBtn = new Button("Esci dal Gioco");
        quitBtn.setStyle("-fx-font-size: 20px; -fx-padding: 10 20; -fx-cursor: hand;");
        quitBtn.setOnAction(e -> System.exit(0));
        
        // Svuotiamo e riempiamo la lista (per la logica del controller)
        pauseButtons.clear();
        pauseButtons.add(resumeBtn);
        pauseButtons.add(backToMenuBtn);
        pauseButtons.add(quitBtn);
        
        // Applichiamo la grafica di base prima di mostrare a schermo
        updatePauseMenuSelection();

        pauseMenu.getChildren().addAll(title, resumeBtn, backToMenuBtn, quitBtn);
    }
    
    // --- AGGIORNAMENTO GRAFICO DEL MENU DI PAUSA ---
    private void updatePauseMenuSelection() {
        for (int i = 0; i < pauseButtons.size(); i++) {
            Button btn = pauseButtons.get(i);
            if (i == currentPauseIndex) {
                // Bottone Selezionato: Lo ingrandiamo un po' e gli diamo un'ombra luminosa gialla
                btn.setScaleX(1.1);
                btn.setScaleY(1.1);
                btn.setEffect(new DropShadow(20, Color.YELLOW));
            } else {
                // Bottone NON Selezionato: Torna normale
                btn.setScaleX(1.0);
                btn.setScaleY(1.0);
                btn.setEffect(null);
            }
        }
    }

    // --- ATTIVA / DISATTIVA LA PAUSA E LA SFOCATURA ---
    private void togglePause() {
        isPaused = !isPaused;
        
        if (isPaused) {
            // Quando si apre la pausa, l'indice torna sempre al primo bottone ("Riprendi")
            currentPauseIndex = 0;
            updatePauseMenuSelection();
            
            int numP = pgsf.utils.Settings.getInstance().getNumberOfPlayers();
            // Serve per evitare che se si mette in pausa saltando, il menu clicchi subito il primo bottone
            wasConfirmPressed = inputManager.isJumpButtonPressed(1)
                                || (numP == 2 && inputManager.isJumpButtonPressed(2));
            
            pauseMenu.setVisible(true);
            view.getRoot().setEffect(new GaussianBlur(25)); 
            pgsf.utils.SoundManager.getInstance().resumeBgm();
        } else {
            pauseMenu.setVisible(false);
            view.getRoot().setEffect(null);
            pgsf.utils.SoundManager.getInstance().pauseBgm();
        }
    }
    
    // --- GESTIONE DELLE ANIMAZIONI NEL MENU PERSONAGGI ---
    private void updatePreviews() {
        if (scene == null) return;
        
        double currentScale = scene.getHeight() / 1080.0;
        double screenW = scene.getWidth();
        double screenH = scene.getHeight();
        int numPlayers = pgsf.utils.Settings.getInstance().getNumberOfPlayers();
        
        // Verifichiamo se dobbiamo aggiornare qualcosa
        boolean p1Changed = (p1CharIndex != lastP1Index) || (p1SkinIndex != lastP1SkinIndex);
        boolean p2Changed = (p2CharIndex != lastP2Index) || (p2SkinIndex != lastP2SkinIndex);
        boolean scaleChanged = (currentScale != lastPreviewScale);

        // --- AGGIORNAMENTO LOGICO (creazione nuovi Player) ---
        if (p1Changed || scaleChanged) {
            p1Preview = createMenuPreviewPlayer(p1CharIndex, p1SkinIndex, currentScale, true);
            p1PreviewRenderer = new pgsf.view.PlayerRenderer(p1Preview);
            //p1PreviewRenderer.setMenuMode();  //! Usato per visualizzare hitbox
        }

        if (p2Changed || scaleChanged) {
            p2Preview = createMenuPreviewPlayer(p2CharIndex, p2SkinIndex, currentScale, false);
            p2PreviewRenderer = new pgsf.view.PlayerRenderer(p2Preview);
            //p2PreviewRenderer.setMenuMode();  //! Usato per visualizzare hitbox
        }

        // --- AGGIORNAMENTO GRAFICO (svuotiamo e riempiamo il livello) ---
        if (p1Changed || p2Changed || scaleChanged) {
            previewLayer.getChildren().clear();
            if (p1PreviewRenderer != null) previewLayer.getChildren().add(p1PreviewRenderer.getNode());
            if (p2PreviewRenderer != null && numPlayers == 2) {
                previewLayer.getChildren().add(p2PreviewRenderer.getNode());
            }
            
            // AGGIORNIAMO GLI INDICI SOLO QUI ALLA FINE
            lastP1Index = p1CharIndex;
            lastP2Index = p2CharIndex;

            // Memorizziamo le ultime skin renderizzate per non ricaricarle a vuoto
            lastP1SkinIndex = p1SkinIndex;
            lastP2SkinIndex = p2SkinIndex;

            lastPreviewScale = currentScale;

            // Mostriamo o nascondiamo il suggerimento testuale dei colori
            // Verifichiamo se almeno uno dei due giocatori sta scegliendo un personaggio con più colori
            boolean p1HasSkins = p1Preview != null && !p1Preview.getAvailableSkins().isEmpty();
            boolean p2HasSkins = (p2Preview != null && !p2Preview.getAvailableSkins().isEmpty() && numPlayers == 2);
            
            if (skinInstructionLabel != null) {
                skinInstructionLabel.setVisible(p1HasSkins || p2HasSkins);
            }
        }

        // --- RENDERING ANIMATO (sempre attivo per far muovere i personaggi) ---
        double margin = 150 * currentScale; 
        if (p1Preview != null) {
            renderSinglePreview(p1Preview, p1PreviewRenderer, margin, screenH - p1Preview.getHeight() - margin);
        }
        if (p2Preview != null && pgsf.utils.Settings.getInstance().getNumberOfPlayers() == 2) {
            renderSinglePreview(p2Preview, p2PreviewRenderer, screenW - p2Preview.getWidth() - margin, screenH - p2Preview.getHeight() - margin);
        }
    }
    
    private void returnToMainMenu() {
        gameLoop.stop(); // Fermiamo definitivamente questo loop di gioco
        pgsf.utils.SoundManager.getInstance().playBgm(menuOSTPath);

        // Ricreiamo la scena del menu principale
        pgsf.scenes.MainMenuScene menu = new pgsf.scenes.MainMenuScene();
        stage.setTitle("Main Menu");
        stage.setScene(menu.getScenaMenu(stage));

        // Manteniamo le impostazioni di fullscreen (il cambio di scena le resetta)
        pgsf.utils.FullscreenHelper.apply(stage, pgsf.utils.Settings.getInstance().isFullscreen());
    }

    // --- TUTTI I METODI HELPER SONO LISTATI QUI SOTTO ---
    private void resetAccumulators(){
        physicsAccumulator = 0.0;
        renderAccumulator = 0.0;
    }

    private void updateFpsCounter(long now) {
        if (now - lastFpsTime >= 1_000_000_000) {
            fpsLabel.setText("FPS: " + framesRendered);
            framesRendered = 0;
            lastFpsTime = now;
        }
    }

    private boolean handleControllerDisconnection(){
        // --- CONTROLLO EMERGENZA DISCONNESSIONE ---
        numPlayers = pgsf.utils.Settings.getInstance().getNumberOfPlayers();
        
        // Attiviamo l'allarme solo se stiamo giocando (non se siamo già nel menu di connessione iniziale)
        if (!waitingForControllers && !waitingForMapSelection) {
            if (inputManager.hasLostControllers(numPlayers)) {
                if (!isDisconnected) { 
                    isDisconnected = true;
                    disconnectMenu.setVisible(true);
                    view.getRoot().setEffect(new GaussianBlur(25));
                }
            }
        }

        // Se siamo in emergenza, fermiamo tutto
        if (isDisconnected) {
            // Dobbiamo continuare ad aggiornare Jamepad qui, così quando 
            // l'utente preme un tasto sul pad appena ricollegato, viene registrato
            inputManager.update();
            
            int numP = pgsf.utils.Settings.getInstance().getNumberOfPlayers();
            
            // Se l'InputManager ci dice che i controller sono stati ricollegati tutti...
            if (!inputManager.hasLostControllers(numP)) {
                
                // ... aspettiamo che il giocatore prema il tasto Salto (X / A) per confermare
                if (inputManager.isJumpButtonPressed(1) || (numP == 2 && inputManager.isJumpButtonPressed(2))) {
                    isDisconnected = false;
                    disconnectMenu.setVisible(false);
                    
                    // Togliamo la sfocatura solo se il gioco NON era in pausa prima del crash
                    if (!isPaused) {
                        view.getRoot().setEffect(null);
                    }
                    
                    // Evitiamo che il personaggio salti accidentalmente appena riparte il gioco
                    wasConfirmPressed = true; 
                }
            }
            return true;
        }
        return false;
    }

    private void handleWaitingForControllersState(){
        // --- MODALITÀ MENU IN PAUSA ---
        inputManager.update(); 
        
        // Leggiamo quanti giocatori devono giocare
        numPlayers = pgsf.utils.Settings.getInstance().getNumberOfPlayers();
        
        if (inputManager.isPlayer1Connected()) {
            p1Label.setText("Giocatore 1: CONNESSO");
            p1Label.setStyle("-fx-font-size: 24px; -fx-text-fill: #00FF00; -fx-font-weight: bold;");
        }
        
        // Aggiorniamo l'etichetta 2 solo se stiamo effettivamente aspettando un secondo giocatore
        if (numPlayers == 2 && inputManager.isPlayer2Connected()) {
            p2Label.setText("Giocatore 2: CONNESSO");
            p2Label.setStyle("-fx-font-size: 24px; -fx-text-fill: #00FF00; -fx-font-weight: bold;");
        }

        // --- LOGICA DI AVVIO INTELLIGENTE ---
        boolean canStartGame = false;
        
        if (numPlayers == 1 && inputManager.isPlayer1Connected()) {
            canStartGame = true; // Basta un controller
        } else if (numPlayers == 2 && inputManager.isPlayer1Connected() && inputManager.isPlayer2Connected()) {
            canStartGame = true; // Servono entrambi i controller
        }

        // Se i requisiti sono soddisfatti si fa partire il gioco
        if (canStartGame) {
            closeConnectionMenu();
        }
    }

    private void handleCharacterSelectionState(){
        inputManager.update();
        long currentTimeMs = System.currentTimeMillis();
        numPlayers = pgsf.utils.Settings.getInstance().getNumberOfPlayers();
        int cols = 4; // Colonne fisse della griglia

        // --- GIOCATORE 1 ---
        if (!p1Confirmed) {
            // Memorizziamo il vecchio personaggio per capire se è cambiato
            int oldCharIndex = p1CharIndex;
            
            if (currentTimeMs - lastCharInputTimeP1 > 200) {
                double x1 = inputManager.getLeftStickX(1);
                double y1 = inputManager.getLeftStickY(1);
                p1CharIndex = calculateNextGridIndex(p1CharIndex, x1, y1, cols);
                
                // Se cambia personaggio, resetta il colore al default
                if (p1CharIndex != oldCharIndex) {
                    lastCharInputTimeP1 = currentTimeMs;
                    p1SkinIndex = 0;
                    pgsf.utils.SoundManager.getInstance().playUiSfx(cursor);
                }
            }

            // Cambio Colore P1
            boolean isL1P1 = inputManager.isL1ButtonPressed(1);
            boolean isR1P1 = inputManager.isR1ButtonPressed(1);
            
            p1SkinIndex = cycleSkinIndex(p1SkinIndex, p1Preview, isL1P1, wasL1P1Pressed, isR1P1, wasR1P1Pressed);
            
            wasL1P1Pressed = isL1P1;
            wasR1P1Pressed = isR1P1;
        }

        // --- GESTIONE DEI TASTI DI CONFERMA E CANCELLAZIONE ---
        boolean p1ConfirmBtn = inputManager.isJumpButtonPressed(1);
        if (p1ConfirmBtn && !wasConfirmP1Pressed){
            p1Confirmed = true;
            pgsf.utils.SoundManager.getInstance().playUiSfx(confirm);
        }
        wasConfirmP1Pressed = p1ConfirmBtn;

        boolean p1CancelBtn = inputManager.isDefendButtonPressed(1); // Tasto "Cerchio"
        if (p1CancelBtn && !wasCancelP1Pressed) p1Confirmed = false;
        wasCancelP1Pressed = p1CancelBtn;

        // --- GIOCATORE 2 ---
        if (numPlayers == 2) {
            if (!p2Confirmed) {
                // Memorizziamo il vecchio personaggio per capire se è cambiato
                int oldCharIndex2 = p2CharIndex;
                
                if (currentTimeMs - lastCharInputTimeP2 > 200) { 
                    double x2 = inputManager.getLeftStickX(2);
                    double y2 = inputManager.getLeftStickY(2);

                    p2CharIndex = calculateNextGridIndex(p2CharIndex, x2, y2, cols);
                    
                    if (p2CharIndex != oldCharIndex2) {
                        lastCharInputTimeP2 = currentTimeMs;
                        p2SkinIndex = 0;
                        pgsf.utils.SoundManager.getInstance().playUiSfx(cursor);
                    }
                }

                // Cambio Colore P2
                boolean isL1P2 = inputManager.isL1ButtonPressed(2);
                boolean isR1P2 = inputManager.isR1ButtonPressed(2);
                
                p2SkinIndex = cycleSkinIndex(p2SkinIndex, p2Preview, isL1P2, wasL1P2Pressed, isR1P2, wasR1P2Pressed);
                
                wasL1P2Pressed = isL1P2;
                wasR1P2Pressed = isR1P2;
            }

            boolean p2ConfirmBtn = inputManager.isJumpButtonPressed(2);
            if (p2ConfirmBtn && !wasConfirmP2Pressed){
                p2Confirmed = true;
                pgsf.utils.SoundManager.getInstance().playUiSfx(confirm);
            }
            wasConfirmP2Pressed = p2ConfirmBtn;

            boolean p2CancelBtn = inputManager.isDefendButtonPressed(2);
            if (p2CancelBtn && !wasCancelP2Pressed) p2Confirmed = false;
            wasCancelP2Pressed = p2CancelBtn;
        } else {
            // Se c'è solo un giocatore, il P2 è auto-confermato (CPU)
            p2Confirmed = true; 
        }

        // Se ENTRAMBI hanno confermato, passiamo alla selezione delle mappe
        if (p1Confirmed && p2Confirmed) {
            closeCharacterSelectionMenu();
        }

        updateCharacterSelectionUI(); // Disegna i movimenti
        
        // Renderizza i personaggi animati scelti
        updatePreviews();
    }

    private int calculateNextGridIndex(int currentIndex, double stickX, double stickY, int cols) {
        int nextIndex = currentIndex;

        if (stickX < -0.5) {
            nextIndex--;
        } else if (stickX > 0.5) {
            nextIndex++;
        } else if (stickY < -0.5) {
            nextIndex -= cols;
        } else if (stickY > 0.5) {
            nextIndex += cols;
        }

        // Ciclo infinito (se esci dai bordi torni all'inizio/fine)
        if (nextIndex < 0) {
            nextIndex = availableCharacters.size() - 1;
        } else if (nextIndex >= availableCharacters.size()) {
            nextIndex = 0;
        }

        return nextIndex;
    }

    private int cycleSkinIndex(int currentSkin, pgsf.model.Player preview, boolean isL1, boolean wasL1, boolean isR1, boolean wasR1) {
        // Se il personaggio non è ancora caricato o non ha skin, manteniamo l'indice attuale
        if (preview == null || preview.getAvailableSkins().isEmpty()) {
            return currentSkin;
        }

        int totalSkins = preview.getAvailableSkins().size();
        int nextSkin = currentSkin;

        // Se L1 è stato appena premuto, vai alla skin precedente
        if (isL1 && !wasL1) {
            pgsf.utils.SoundManager.getInstance().playUiSfx(cursor);
            nextSkin--;
            if (nextSkin < 0) {
                nextSkin = totalSkins - 1;
            }
        }

        // Se R1 è stato appena premuto, vai alla skin successiva
        if (isR1 && !wasR1) {
            pgsf.utils.SoundManager.getInstance().playUiSfx(cursor);
            nextSkin++;
            if (nextSkin >= totalSkins) {
                nextSkin = 0;
            }
        }

        return nextSkin;
    }

    private void handleMapSelectionState(){
        inputManager.update();
                    
        long currentTimeMs = System.currentTimeMillis();
        double xInput = inputManager.getLeftStickX(1); 
        double yInput = inputManager.getLeftStickY(1); // Leggiamo anche l'asse Y
        
        if (currentTimeMs - lastMenuInputTime > 250) {
            // Calcoliamo quante colonne ci sono fisicamente a schermo in questo momento
            // (300 di larghezza immagine + 40 di gap = 340)
            int cols = Math.max(1, (int) (mapsContainer.getWidth() / 340));

            if (xInput < -0.5) { // SINISTRA
                currentMapIndex--;
                if (currentMapIndex < 0) currentMapIndex = availableMaps.size() - 1;
                selectMapAndPreview(currentMapIndex, currentTimeMs);

            } else if (xInput > 0.5) { // DESTRA
                currentMapIndex++;
                if (currentMapIndex >= availableMaps.size()) currentMapIndex = 0;
                selectMapAndPreview(currentMapIndex, currentTimeMs);

            } else if (yInput < -0.5) { // SU (salta alla riga sopra)
                if (currentMapIndex - cols >= 0) {
                    currentMapIndex -= cols;
                    selectMapAndPreview(currentMapIndex, currentTimeMs);
                }

            } else if (yInput > 0.5) { // GIÙ (salta alla riga sotto)
                int maxIndex = availableMaps.size() - 1;

                // Calcoliamo in quale riga ci troviamo e qual è l'ultima riga disponibile
                int currentRow = currentMapIndex / cols;
                int maxRow = maxIndex / cols;

                // Se non siamo già all'ultima riga, possiamo scendere
                if (currentRow < maxRow) {
                    currentMapIndex += cols;

                    // Se scendendo finiamo in un "buco vuoto" (perché l'ultima riga 
                    // ha meno colonne), calamitiamo il cursore all'ultima mappa
                    if (currentMapIndex > maxIndex) {
                        currentMapIndex = maxIndex;
                    }

                    selectMapAndPreview(currentMapIndex, currentTimeMs);
                }
            }
        }

        boolean isConfirm = inputManager.isJumpButtonPressed(1);
        if (isConfirm && !wasConfirmPressed) {
            confirmMapSelection();
            pgsf.utils.SoundManager.getInstance().pauseBgm();
        }
        wasConfirmPressed = isConfirm;
    }

    private void selectMapAndPreview(int newIndex, long currentTimeMs){
        pgsf.utils.SoundManager.getInstance().playUiSfx(cursor);
        updateMapSelectionUI();
        updateBackgroundPreview();	// Aggiorna la preview della mappa nello sfondo
        lastMenuInputTime = currentTimeMs;
    }

    private void handleGameplayState(long frameTime){
        // ==========================================
        //         FASE DI GIOCO E COMBATTIMENTO
        // ==========================================

        checkPauseInput();

        // --- GESTIONE DELLA FISICA ---
        if (isPaused) {
            handlePauseMenuNavigation();

        } else {
            // Gioco non in pausa, i giocatori possono muoversi

            physicsAccumulator += frameTime;

            // --- CONTROLLO SE IL GIOCO È FINITO ---
            if (model.getIsGameOver()) {
                // Il gioco è finito (la fisica viene saltata)
                physicsAccumulator = 0; // Svuotiamo l'accumulatore per congelare il tempo

                handleVictoryScreen();
            } else {
                // IL GIOCO NON È FINITO (calcolo normale della fisica)
                // Aggiorniamo la fisica finchè l'accumulatore è maggiore del tempo per tick
                // In questo modo, se il gioco va lento, la fisica "recupera" i tick persi senza saltare frame
                //es: se il gioco va a 100 TPS, ogni frame dura 10ms, quindi l'accumulatore accumula 10ms per frame.
                // Quando l'accumulatore supera 5ms (1 tick), viene eseguito un update della fisica, e l'accumulatore viene ridotto di 5ms.
                // In questo modo, se il gioco va lento, la fisica "recupera" i tick persi senza saltare frame
                while (physicsAccumulator >= pgsf.utils.GameConfig.TIME_PER_TICK) {
                    inputManager.update(); // Mantiene fluido il movimento     
                    model.update(inputManager); 
                    physicsAccumulator -= pgsf.utils.GameConfig.TIME_PER_TICK;
                    for (pgsf.model.SoundEvent event : model.pollSoundEvents()) {
                        pgsf.utils.SoundManager.getInstance().playSfx(event);
                    }
                }
            }
        }

        // --- RENDER GRAFICO (gira sempre, sia in gioco che in pausa) ---
        renderAccumulator += frameTime;
        double targetFrameTime = 1_000_000_000.0 / pgsf.utils.Settings.getInstance().getTargetFps();

        if (renderAccumulator >= targetFrameTime) {
            view.render(model);
            framesRendered++;
            renderAccumulator %= targetFrameTime;
        }
    }

    private void checkPauseInput(){
        // --- LETTURA TASTO PAUSA ---
        // Aggiorniamo i controller per leggere il tasto Pause
        inputManager.update(); 
        
        isP1Pause = inputManager.isPauseButtonPressed(1);
        isP2Pause = inputManager.isPauseButtonPressed(2);

        // Se il tasto viene premuto in questo preciso frame (e non lo era prima)
        if ((isP1Pause && !wasP1Pause) || (isP2Pause && !wasP2Pause)) {
            togglePause();
        }
        // Salviamo in memoria lo stato per il prossimo frame
        wasP1Pause = isP1Pause;
        wasP2Pause = isP2Pause;
    }

    private void handlePauseMenuNavigation(){
        // Se siamo in pausa, azzeriamo l'accumulatore fisico.
        // Questo evita che, togliendo la pausa, il gioco cerchi di "recuperare"
        // tutti i secondi persi muovendo i giocatori in un frame unico
        physicsAccumulator = 0; 
        
        // ==========================================
        //  NAVIGAZIONE MENU DI PAUSA CON CONTROLLER
        // ==========================================
        long currentTimeMs = System.currentTimeMillis();
        int numP = pgsf.utils.Settings.getInstance().getNumberOfPlayers();

        // Leggiamo la levetta verticale di P1 e (se in modalità 2 giocatori) di P2
        double y1 = inputManager.getLeftStickY(1);
        double y2 = (numP == 2) ? inputManager.getLeftStickY(2) : 0.0;

        // Prendiamo l'input di chi sta effettivamente inclinando la levetta oltre la soglia
        double yInput = (Math.abs(y1) > 0.5) ? y1 : y2;

        // Il delay (200ms) serve per permettere all'utente di scorrere un bottone alla volta
        if (currentTimeMs - lastMenuInputTime > 200) {
            if (yInput < -0.5) { // Analogico verso l'ALTO
                currentPauseIndex--;
                if (currentPauseIndex < 0) currentPauseIndex = pauseButtons.size() - 1; // Ritorna all'ultimo
                updatePauseMenuSelection();
                pgsf.utils.SoundManager.getInstance().playUiSfx(cursor);
                lastMenuInputTime = currentTimeMs;
            } else if (yInput > 0.5) { // Analogico verso il BASSO
                currentPauseIndex++;
                if (currentPauseIndex >= pauseButtons.size()) currentPauseIndex = 0; // Ritorna al primo
                updatePauseMenuSelection();
                pgsf.utils.SoundManager.getInstance().playUiSfx(cursor);
                lastMenuInputTime = currentTimeMs;
            }
        }

        // Selezione con il tasto del Salto (X / A) da parte di P1 o P2
        boolean p1Confirm = inputManager.isJumpButtonPressed(1);
        boolean p2Confirm = (numP == 2) && inputManager.isJumpButtonPressed(2);
        boolean isConfirm = p1Confirm || p2Confirm;

        if (isConfirm && !wasConfirmPressed) {
            pgsf.utils.SoundManager.getInstance().playUiSfx(confirm);
            // .fire() simula il click sul pulsante selezionato
            pauseButtons.get(currentPauseIndex).fire();
        }
        wasConfirmPressed = isConfirm;
    }

    private void handleVictoryScreen(){
        if (!isVictoryScreenActive) {
            isVictoryScreenActive = true;
            victoryStartTime = System.currentTimeMillis();
            view.showVictoryScreen(model.getWinner()); // Mostra l'immagine di vittoria
        } else {
            // Controlliamo se sono passati 2 secondi (2000 millisecondi)
            if (!canSkipVictory && (System.currentTimeMillis() - victoryStartTime > 2000)) {
                canSkipVictory = true;
                view.showContinueText(); // Appare la scritta in basso a destra
            }

            // Se si può saltare e viene premuto un tasto (salto o pugno di uno dei due)
            if (canSkipVictory && (inputManager.isJumpButtonPressed(1) || inputManager.isPunchButtonPressed(1) || 
                                    inputManager.isJumpButtonPressed(2) || inputManager.isPunchButtonPressed(2))) {
                returnToMainMenu();
            }
        }
    }

    // --- Crea e configura il Player per l'anteprima nel menu ---
    private pgsf.model.Player createMenuPreviewPlayer(int charIndex, int skinIndex, double scale, boolean facingRight) {
        CharacterData data = availableCharacters.get(charIndex);
        if (data.factory == null) {
            return null;
        }

        pgsf.model.Player preview = data.factory.create(new Point(0, 0));
        preview.updateDynamicScale(scale);
        preview.setFacingRight(facingRight);
        preview.setGrounded(true);
        preview.setInMenuMode(true); // Indica che deve usare MENU_IDLE
        preview.setSkinIndex(skinIndex); // Applica il colore scelto
        return preview;
    }

    // --- Posiziona e disegna un singolo personaggio di anteprima ---
    private void renderSinglePreview(pgsf.model.Player preview, pgsf.view.PlayerRenderer renderer, double x, double y) {
        if (preview != null && renderer != null) {
            preview.setPosition(new Point(x, y));
            preview.updateAnimationState();
            renderer.render(preview);
        }
    }

    // --- Costruisce il singolo riquadro (card) di un personaggio ---
    private VBox createCharacterCard(CharacterData c) {
        VBox singleCharBox = new VBox(10); 
        singleCharBox.setAlignment(Pos.CENTER);

        // StackPane per sovrapporre i cursori P1 e P2 all'immagine
        StackPane imageContainer = new StackPane();
        imageContainer.setPrefSize(120, 120);

        ImageView pfp = new ImageView();
        pfp.setFitWidth(120); 
        pfp.setFitHeight(120);
        pfp.setSmooth(false); 
        
        try {
            String imageURL = getClass().getResource(c.pfpPath).toExternalForm();
            Image img = new Image(imageURL, 120, 120, true, false);
            if (!img.isError()) pfp.setImage(img);
        } catch (Exception e) {
            System.out.println("Nessuna foto trovata al percorso: " + c.pfpPath);
        }

        // Etichette P1 e P2 (inizialmente invisibili)
        Label p1Cursor = new Label("P1");
        p1Cursor.setStyle("-fx-background-color: red; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 2 5;");
        StackPane.setAlignment(p1Cursor, Pos.TOP_LEFT);
        p1Cursor.setVisible(false);

        Label p2Cursor = new Label("P2");
        p2Cursor.setStyle("-fx-background-color: blue; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 2 5;");
        StackPane.setAlignment(p2Cursor, Pos.BOTTOM_RIGHT);
        p2Cursor.setVisible(false);

        // Rettangolo di selezione
        javafx.scene.shape.Rectangle border = new javafx.scene.shape.Rectangle(128, 128);
        border.setFill(Color.TRANSPARENT);
        border.setStrokeWidth(4);
        border.setStroke(Color.TRANSPARENT);

        imageContainer.getChildren().addAll(border, pfp, p1Cursor, p2Cursor);

        Label nameLabel = new Label(c.displayName);
        nameLabel.setStyle("-fx-font-size: 20px; -fx-text-fill: white; -fx-font-weight: bold;");

        singleCharBox.getChildren().addAll(imageContainer, nameLabel);
        return singleCharBox;
    }

    // --- Costruisce il singolo riquadro (card) di una mappa ---
    private VBox createMapCard(MapData map) {
        VBox singleMapBox = new VBox(15); 
        singleMapBox.setAlignment(Pos.CENTER);

        ImageView thumb = new ImageView();
        thumb.setFitWidth(300); 
        thumb.setFitHeight(170);
        thumb.setPreserveRatio(false); 
        
        try {
            Image img = new Image(getClass().getResourceAsStream(map.imagePath));
            if (!img.isError()) thumb.setImage(img);
        } catch (Exception e) {
            System.out.println("Nessuna foto trovata: " + map.imagePath);
        }

        // Rettangolo con angoli smussati usato come maschera di ritaglio
        javafx.scene.shape.Rectangle clipRect = new javafx.scene.shape.Rectangle(300, 170);
        clipRect.setArcWidth(20);
        clipRect.setArcHeight(20);
        thumb.setClip(clipRect);

        Label nameLabel = new Label(map.displayName);
        nameLabel.setStyle("-fx-font-size: 24px; -fx-text-fill: white; -fx-font-weight: bold;");

        singleMapBox.getChildren().addAll(thumb, nameLabel);
        return singleMapBox;
    }
}