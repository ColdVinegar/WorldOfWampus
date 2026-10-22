package com.example.worldofwampus;

import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class HelloController {
    @FXML private Canvas worldCanvas;
    @FXML private Canvas mindCanvas;
    private GraphicsContext worldGraphics;
    private GraphicsContext mindGraphics;

    @FXML private Spinner<Integer> heightSpinner;
    @FXML private Spinner<Integer> widthSpinner;
    @FXML private Spinner<Integer> pitsSpinner;

    private int height;
    private int width;
    private int pits;

    private Environment env;
    private Hero hero;

    final int HEIGHT = 30;
    final int WIDTH = 30;
    final int PITS = 50;

    private final int NODE_SIZE = 25;
    private final Image imgHero = loadImage("/com/example/worldofwampus/Hero.png");
    private final Image imgWampus = loadImage("/com/example/worldofwampus/Wampus.png");
    private final Image imgPit = loadImage("/com/example/worldofwampus/Pit.png");
    private final Image imgGold = loadImage("/com/example/worldofwampus/Gold.png");
    private final Image imgSmell = loadImage("/com/example/worldofwampus/Smell.png");
    private final Image imgStench = loadImage("/com/example/worldofwampus/Stench.png");
    private final Image imgGlitter = loadImage("/com/example/worldofwampus/Glitter.png");
    private final Image imgSmellStench = loadImage("/com/example/worldofwampus/Smell+Stench.png");
    private final Image imgSmellGlitter = loadImage("/com/example/worldofwampus/Smell+Glitter.png");
    private final Image imgGuessWampus = loadImage("/com/example/worldofwampus/GuessWampus.png");
    private final Image imgGuessGold = loadImage("/com/example/worldofwampus/GuessGold.png");
    private final Image imgGuessPit = loadImage("/com/example/worldofwampus/GuessPit.png");
    private final Image imgGuessWampusPit = loadImage("/com/example/worldofwampus/GuessWampusPit.png");
    private final Image imgGuessGoldPit = loadImage("/com/example/worldofwampus/GuessGoldPit.png");

    @FXML
    void initialize(){
        worldGraphics = worldCanvas.getGraphicsContext2D();
        mindGraphics = mindCanvas.getGraphicsContext2D();

        setDefaults();
        resetSpinners();

        heightSpinner.valueProperty().addListener((obs, oldVal, newVal) -> {
            this.height = newVal;
            updateSpinners();
            switchControls(false);
        });
        widthSpinner.valueProperty().addListener((obs, oldVal, newVal) -> {
            this.width = newVal;
            updateSpinners();
            switchControls(false);
        });
        pitsSpinner.valueProperty().addListener((obs, oldVal, newVal) -> {
            this.pits = newVal;
            switchControls(false);
        });
    }

    @FXML
    private void resetSpinners(){
        heightSpinner.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(10, 200, HEIGHT)
        );
        widthSpinner.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(10, 200, WIDTH)
        );
        pitsSpinner.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(0, (int)(HEIGHT*WIDTH*0.75), PITS)
        );
    }

    @FXML
    private void updateSpinners(){
        pitsSpinner.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(10, (int)(this.height*this.width*0.75), (int)(this.height*this.width*0.2))
        );
    }

    private void setDefaults(){
        this.height = HEIGHT;
        this.width = WIDTH;
        this.pits = PITS;
    }

    @FXML
    private void switchControls(boolean key){
        //TODO
    }

    @FXML
    void onGenerateClicked(){
        this.env = new Environment(height, width);
        load();
    }

    @FXML
    void onStepClicked(){
        hero.step(env);
        worldRender();
        mindRender();
    }

    @FXML
    private void load(){
        hero = new Hero(0, 0);
        env.spawnWampus(new int[]{hero.getY(), hero.getX()});
        env.generatePits(pits, new int[]{hero.getY(), hero.getX()});
        worldRender();
        mindRender();
    }

    @FXML
    private void worldRender(){
        worldCanvas.setWidth(this.env.getWidth()  * NODE_SIZE);
        worldCanvas.setHeight(this.env.getHeight() * NODE_SIZE);
        GraphicsContext wgc = worldCanvas.getGraphicsContext2D();
        wgc.clearRect(0, 0, this.env.getWidth()* NODE_SIZE, this.env.getHeight()* NODE_SIZE);
        wgc.setStroke(Color.BLACK);
        wgc.setLineWidth(2);

        for (int r = 0; r <= env.getHeight(); r++) {
            double y = r * NODE_SIZE;
            wgc.strokeLine(0, y, env.getWidth() * NODE_SIZE, y);
        }
        for (int c = 0; c <= env.getWidth(); c++) {
            double x = c * NODE_SIZE;
            wgc.strokeLine(x, 0, x, env.getHeight() * NODE_SIZE);
        }

        for (int r = 0; r < this.env.getHeight(); r++) {
            for (int c = 0; c < this.env.getWidth(); c++) {
                double y = r * NODE_SIZE;
                double x = c * NODE_SIZE;
                EnumMap<EnvObjectType, EnvObject> node = env.getObject(r, c);
                if (!node.isEmpty()){
                    Image image = null;
                    if (node.get(EnvObjectType.GLITTER) != null) image = imgGlitter;
                    if (node.get(EnvObjectType.STENCH) != null) image = imgStench;
                    if (node.get(EnvObjectType.SMELL) != null){
                        image = imgSmell;
                        if (node.get(EnvObjectType.GLITTER) != null) image = imgSmellGlitter;
                        if (node.get(EnvObjectType.STENCH) != null) image = imgSmellStench;
                    }
                    if (node.get(EnvObjectType.WAMPUS) != null) image = imgWampus;
                    if (node.get(EnvObjectType.GOLD) != null) image = imgGold;
                    if (node.get(EnvObjectType.PIT) != null) image = imgPit;
                    if (image != null) {
                        worldGraphics.drawImage(
                                image,
                                x,
                                y,
                                NODE_SIZE,
                                NODE_SIZE
                        );
                    }
                }
            }
        }
        Image image = imgHero;
        if (image != null) {
            worldGraphics.drawImage(
                    image,
                    hero.getX()* NODE_SIZE,
                    hero.getY()* NODE_SIZE,
                    NODE_SIZE,
                    NODE_SIZE
            );
        }
    }

    @FXML
    private void mindRender() {
        mindCanvas.setWidth(this.env.getWidth() * NODE_SIZE);
        mindCanvas.setHeight(this.env.getHeight() * NODE_SIZE);
        GraphicsContext mgc = mindCanvas.getGraphicsContext2D();
        mgc.clearRect(0, 0, this.env.getWidth() * NODE_SIZE, this.env.getHeight() * NODE_SIZE);
        mgc.setStroke(Color.BLACK);
        mgc.setLineWidth(2);

        for (int r = 0; r <= env.getHeight(); r++) {
            double y = r * NODE_SIZE;
            mgc.strokeLine(0, y, env.getWidth() * NODE_SIZE, y);
        }
        for (int c = 0; c <= env.getWidth(); c++) {
            double x = c * NODE_SIZE;
            mgc.strokeLine(x, 0, x, env.getHeight() * NODE_SIZE);
        }

        Map<MindMapNode, List<MindMapNode>> parents = hero.getMind().getParents();
        for (MindMapNode parent : parents.keySet()) {
            if (!parents.get(parent).isEmpty()) {
                int y = parent.y, x = parent.x;
                double pY = y * NODE_SIZE;
                double pX = x * NODE_SIZE;

                EnumMap<EnvObjectType, EnvObject> node = env.getObject(y, x);
                if (!node.isEmpty()) {
                    Image image = null;
                    if (node.get(EnvObjectType.GLITTER) != null) image = imgGlitter;
                    if (node.get(EnvObjectType.STENCH) != null) image = imgStench;
                    if (node.get(EnvObjectType.SMELL) != null) {
                        image = imgSmell;
                        if (node.get(EnvObjectType.GLITTER) != null) image = imgSmellGlitter;
                        if (node.get(EnvObjectType.STENCH) != null) image = imgSmellStench;
                    }
                    if (image != null) {
                        mindGraphics.drawImage(
                                image,
                                pX,
                                pY,
                                NODE_SIZE,
                                NODE_SIZE
                        );
                    }
                }
            }
        }

        Map<MindMapNode, List<MindMapNode>> children = hero.getMind().getChildren();
        for (MindMapNode child : children.keySet()) {
            int y = child.y, x = child.x;
            double pY = y * NODE_SIZE;
            double pX = x * NODE_SIZE;

            EnumMap<EnvObjectType, GuessType> guesses = child.getGuesses();

            Image image = null;
            if (guesses.get(EnvObjectType.GOLD) == GuessType.MAYBE) image = imgGuessGold;
            if (guesses.get(EnvObjectType.WAMPUS) == GuessType.MAYBE) image = imgGuessWampus;
            if (guesses.get(EnvObjectType.PIT) == GuessType.MAYBE) {
                image = imgGuessPit;
                if (guesses.get(EnvObjectType.GOLD) == GuessType.MAYBE) image = imgGuessGoldPit;
                if (guesses.get(EnvObjectType.WAMPUS) == GuessType.MAYBE) image = imgGuessWampusPit;
            }
            if (guesses.get(EnvObjectType.GOLD) == GuessType.HAVE) image = imgGuessGold;
            if (guesses.get(EnvObjectType.WAMPUS) == GuessType.HAVE) image = imgGuessWampus;
            if (guesses.get(EnvObjectType.PIT) == GuessType.HAVE) image = imgGuessPit;
            if (image != null) {
                mindGraphics.drawImage(
                        image,
                        pX,
                        pY,
                        NODE_SIZE,
                        NODE_SIZE
                );
            }
        }
        Image image = imgHero;
        if (image != null) {
            mindGraphics.drawImage(
                    image,
                    hero.getX() * NODE_SIZE,
                    hero.getY() * NODE_SIZE,
                    NODE_SIZE,
                    NODE_SIZE
            );
        }
    }

    private Image loadImage(String resourcePath) {
        var stream = getClass().getResourceAsStream(resourcePath);
        if (stream == null) {
            System.err.println("Image not found: " + resourcePath);
            return null;
        }
        return new Image(stream);
    }
}
