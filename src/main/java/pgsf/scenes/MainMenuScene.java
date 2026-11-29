package pgsf.scenes;

import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.transform.Scale;
import javafx.stage.Stage;
import pgsf.controller.GameController;
import pgsf.utils.Button;
import pgsf.utils.ScalableBackground;

public class MainMenuScene {

    // Stessa risoluzione di design usata in SettingsScene, per coerenza tra le schermate
    private static final double BASE_WIDTH = 1280;
    private static final double BASE_HEIGHT = 720;

    public Scene getScenaMenu(Stage stage) {
        // Facciamo partire la musica di background
        pgsf.utils.SoundManager.getInstance().playBgm("/Sounds/BG/Street_Fighter_II_SNES-Opening_Title.wav");

        StackPane root = new StackPane();

        // Il contenuto (bottoni) viene "congelato" alla dimensione di design e poi
        // scalato con una Scale transform uniforme, esattamente come in SettingsScene.
        StackPane content = new StackPane();
        content.setPrefSize(BASE_WIDTH, BASE_HEIGHT);
        content.setMaxSize(BASE_WIDTH, BASE_HEIGHT);
        content.setMinSize(BASE_WIDTH, BASE_HEIGHT);

        VBox MenuButContainer = new VBox(20);
        MenuButContainer.setAlignment(Pos.CENTER);
        MenuButContainer.setTranslateY(150);

        Button[] MenuButList = new Button[3];

        java.net.URL path = getClass().getResource("/Buttons/MainMenuAtlas.png");

        if (path == null) {
            System.out.println("Caricamento dell'atlas dei pulsanti fallito. Controlla il nome o la cartella!\nMessaggio d'errore generato in 'MainMenuScene.java' alla riga 36.");
            System.exit(1);
        } else {
            MenuButList[0] = new Button(path.toExternalForm(), 0, 0, 140, 56);
            MenuButList[1] = new Button(path.toExternalForm(), 0, 56, 140, 56);
            MenuButList[2] = new Button(path.toExternalForm(), 0, 112, 140, 56);
        }

        MenuButList[0].setAction(() -> {
            stage.setTitle("Play Game");

            GameController controller = new GameController(stage);
            controller.startGame();
            stage.centerOnScreen();
            pgsf.utils.FullscreenHelper.apply(stage, pgsf.utils.Settings.getInstance().isFullscreen());
        });
        MenuButList[1].setAction(() -> {
            stage.setTitle("Settings Menu");

            SettingsScene settingsScene = new SettingsScene();
            Scene currentMenuScene = root.getScene();

            stage.setScene(settingsScene.getSettingsScene(stage, currentMenuScene));
            pgsf.utils.FullscreenHelper.apply(stage, pgsf.utils.Settings.getInstance().isFullscreen());
        });
        MenuButList[2].setAction(() -> {
            System.exit(0);
        });

        MenuButContainer.getChildren().addAll(MenuButList);
        content.getChildren().add(MenuButContainer);

        Scene mainMenuScene = new Scene(root);

        // --- SFONDO: ImageView con scaling "cover" uniforme, sempre centrato ---
        ImageView background = ScalableBackground.create("/MenuBackgrounds/IMG-20261111-WA0065.jpg", mainMenuScene);
        root.getChildren().add(background);
        root.getChildren().add(content);

        // --- Alternanza dello sfondo tra le due versioni ogni 0.5 secondi ---
        javafx.scene.image.Image bgA = background.getImage();
        javafx.scene.image.Image bgB = new javafx.scene.image.Image(
                getClass().getResource("/MenuBackgrounds/IMG-20261111-WA0066.jpg").toExternalForm());
        javafx.animation.Timeline blink = new javafx.animation.Timeline(
                new javafx.animation.KeyFrame(javafx.util.Duration.millis(500),
                        e -> background.setImage(background.getImage() == bgA ? bgB : bgA)));
        blink.setCycleCount(javafx.animation.Animation.INDEFINITE);
        blink.play();
        // Ferma l'animazione quando si esce dal menu, la riavvia quando si torna
        mainMenuScene.windowProperty().addListener((obs, oldW, newW) -> {
            if (newW == null) blink.stop(); else blink.play();
        });

        Scale scale = new Scale(1, 1, BASE_WIDTH / 2, BASE_HEIGHT / 2);
        content.getTransforms().add(scale);

        // Stesso fattore (Math.max, "cover") usato per lo sfondo: contenuto e sfondo
        // devono scalare insieme allo stesso ritmo, altrimenti si disallineano.
        Runnable updateScale = () -> {
            double factorX = mainMenuScene.getWidth() / BASE_WIDTH;
            double factorY = mainMenuScene.getHeight() / BASE_HEIGHT;
            double factor = Math.max(factorX, factorY);
            scale.setX(factor);
            scale.setY(factor);
        };

        mainMenuScene.widthProperty().addListener((obs, oldVal, newVal) -> updateScale.run());
        mainMenuScene.heightProperty().addListener((obs, oldVal, newVal) -> updateScale.run());
        updateScale.run();

        return mainMenuScene;
    }
}