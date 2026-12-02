package com.example.worldofwampus;

import javafx.animation.AnimationTimer;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;

import java.util.EnumMap;

public class HelloController{
    @FXML private Canvas worldCanvas;
    @FXML private Canvas mindCanvas;
    private GraphicsContext worldGraphics;
    private GraphicsContext mindGraphics;

    @FXML private Spinner<Integer> heightSpinner;
    @FXML private Spinner<Integer> widthSpinner;
    @FXML private Spinner<Integer> pitsSpinner;
    @FXML private Slider speedSlider;
    @FXML private Label speedLabel;
    @FXML private Label statusLabel;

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

    private AnimationTimer playTimer;
    private boolean running = false;
    private long lastStepTime = 0L;
    private static final long MIN_INTERVAL_NS = 5_000_000L;
    private static final long MAX_INTERVAL_NS = 1_000_000_000L;

    @FXML
    void initialize(){
        worldGraphics = worldCanvas.getGraphicsContext2D();
        mindGraphics = mindCanvas.getGraphicsContext2D();

        setDefaults();
        resetSpinners();
        speedSlider.setValue(5.0);
        updateSpeedLabel();

        heightSpinner.valueProperty().addListener((obs, oldVal, newVal) ->{
            this.height = newVal;
            updateSpinners();
            switchControls(false);
        });
        widthSpinner.valueProperty().addListener((obs, oldVal, newVal) ->{
            this.width = newVal;
            updateSpinners();
            switchControls(false);
        });
        pitsSpinner.valueProperty().addListener((obs, oldVal, newVal) ->{
            this.pits = newVal;
            switchControls(false);
        });
        speedSlider.valueProperty().addListener((obs, oldVal, newVal) -> updateSpeedLabel());

        switchControls(false);
    }

    private void updateSpeedLabel(){
        if(speedLabel == null || speedSlider == null) return;
        speedLabel.setText(String.format("Speed: %.1fx", speedSlider.getValue()));
    }

    private long getStepIntervalNs(){
        double speed = speedSlider.getValue();
        double t =(speed - 0.1) / 9.9;
        double interval = MAX_INTERVAL_NS +(MIN_INTERVAL_NS - MAX_INTERVAL_NS) * t;
        return(long) interval;
    }

    private void setDefaults(){
        this.height = HEIGHT;
        this.width = WIDTH;
        this.pits = PITS;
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
                new SpinnerValueFactory.IntegerSpinnerValueFactory(0,(int)(HEIGHT*WIDTH*0.75), PITS)
        );
    }

    @FXML
    private void updateSpinners(){
        pitsSpinner.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(0,(int)(this.height*this.width*0.75), Math.min(PITS,(int)(this.height*this.width*0.2)))
        );
    }

    private void switchControls(boolean key){
        heightSpinner.setDisable(!key);
        widthSpinner.setDisable(!key);
        pitsSpinner.setDisable(!key);
        speedSlider.setDisable(false);
    }

    @FXML
    void onGenerateClicked(){
        pauseSimulation();
        this.env = new Environment(height, width);
        load();
        switchControls(true);
    }

    @FXML
    void onStepClicked(){
        if(running || env == null || hero == null) return;
        performStep();
    }

    @FXML
    void onPlayPauseClicked(){
        if(env == null || hero == null) return;

        if(running){
            pauseSimulation();
        }else{
            startSimulation();
        }
    }

    private void startSimulation(){
        if(isFinished()) return;
        running = true;
        lastStepTime = 0L;
        if(playTimer == null) createPlayTimer();
        playTimer.start();
        updateRunButton();
        switchControls(false);
    }

    private void pauseSimulation(){
        running = false;
        if(playTimer != null) playTimer.stop();
        updateRunButton();
        if(env != null) switchControls(true);
    }

    private void updateRunButton(){
        if(runBtn != null) runBtn.setText(running ? "⏸" : "▶");
    }

    @FXML private javafx.scene.control.Button runBtn;

    private void createPlayTimer(){
        playTimer = new AnimationTimer(){
            @Override
            public void handle(long now){
                if(!running) return;
                long interval = getStepIntervalNs();
                if(now - lastStepTime < interval) return;
                lastStepTime = now;

                performStep();
                if(isFinished()) pauseSimulation();
            }
        };
    }

    private void performStep(){
        if(env == null || hero == null || isFinished()) return;
        hero.step(env);
        worldRender();
        mindRender();
        updateStatus();
    }

    private boolean isFinished(){
        return hero != null && hero.hasGold() && hero.isAtStart();
    }

    private void updateStatus(){
        if(statusLabel == null || hero == null) return;
        if(hero.hasGold() && hero.isAtStart()){
            statusLabel.setText("Победа");
        }else if(hero.hasGold()){
            statusLabel.setText("Золото найдено, возвращение на старт...");
        }else if(hero.isWampusDead()){
            statusLabel.setText("Вампус убит, поиск золота...");
        }else{
            statusLabel.setText("Изучение мира...");
        }
    }

    @FXML
    private void load(){
        pauseSimulation();
        hero = new Hero(0, 0);
        env.spawnWampus(new int[]{hero.getY(), hero.getX()});
        env.generatePits(pits, new int[]{hero.getY(), hero.getX()});
        worldRender();
        mindRender();
        updateStatus();
    }

    @FXML
    private void worldRender(){
        if(env == null) return;
        worldCanvas.setWidth(env.getWidth() * NODE_SIZE);
        worldCanvas.setHeight(env.getHeight() * NODE_SIZE);
        GraphicsContext wgc = worldCanvas.getGraphicsContext2D();
        wgc.clearRect(0, 0, env.getWidth()* NODE_SIZE, env.getHeight()* NODE_SIZE);
        wgc.setStroke(Color.BLACK);
        wgc.setLineWidth(2);

        for(int r = 0; r <= env.getHeight(); r++){
            double y = r * NODE_SIZE;
            wgc.strokeLine(0, y, env.getWidth() * NODE_SIZE, y);
        }
        for(int c = 0; c <= env.getWidth(); c++){
            double x = c * NODE_SIZE;
            wgc.strokeLine(x, 0, x, env.getHeight() * NODE_SIZE);
        }

        for(int r = 0; r < env.getHeight(); r++){
            for(int c = 0; c < env.getWidth(); c++){
                double y = r * NODE_SIZE;
                double x = c * NODE_SIZE;
                EnumMap<EnvObjectType, EnvObject> node = env.getObject(r, c);
                if(!node.isEmpty()){
                    Image image = null;
                    if(node.get(EnvObjectType.GLITTER) != null) image = imgGlitter;
                    if(node.get(EnvObjectType.STENCH) != null) image = imgStench;
                    if(node.get(EnvObjectType.SMELL) != null){
                        image = imgSmell;
                        if(node.get(EnvObjectType.GLITTER) != null) image = imgSmellGlitter;
                        if(node.get(EnvObjectType.STENCH) != null) image = imgSmellStench;
                    }
                    if(node.get(EnvObjectType.WAMPUS) != null) image = imgWampus;
                    if(node.get(EnvObjectType.GOLD) != null) image = imgGold;
                    if(node.get(EnvObjectType.PIT) != null) image = imgPit;
                    if(image != null) worldGraphics.drawImage(image, x, y, NODE_SIZE, NODE_SIZE);
                }
            }
        }
        if(imgHero != null){
            worldGraphics.drawImage(imgHero, hero.getX()*NODE_SIZE, hero.getY()*NODE_SIZE, NODE_SIZE, NODE_SIZE);
        }
    }

    @FXML
    private void mindRender(){
        if(env == null || hero == null) return;
        mindCanvas.setWidth(env.getWidth() * NODE_SIZE);
        mindCanvas.setHeight(env.getHeight() * NODE_SIZE);
        GraphicsContext mgc = mindCanvas.getGraphicsContext2D();
        mgc.clearRect(0, 0, env.getWidth() * NODE_SIZE, env.getHeight() * NODE_SIZE);
        mgc.setStroke(Color.BLACK);
        mgc.setLineWidth(2);

        for(int r = 0; r <= env.getHeight(); r++){
            double y = r * NODE_SIZE;
            mgc.strokeLine(0, y, env.getWidth() * NODE_SIZE, y);
        }
        for(int c = 0; c <= env.getWidth(); c++){
            double x = c * NODE_SIZE;
            mgc.strokeLine(x, 0, x, env.getHeight() * NODE_SIZE);
        }

        for(MindMapNode node : hero.getMind().getNodes()){
            Image image = chooseMindImage(node);
            if(image == null) continue;
            mindGraphics.drawImage(image, node.x * NODE_SIZE, node.y * NODE_SIZE, NODE_SIZE, NODE_SIZE);
        }

        if(imgHero != null){
            mindGraphics.drawImage(imgHero, hero.getX() * NODE_SIZE, hero.getY() * NODE_SIZE, NODE_SIZE, NODE_SIZE);
        }
    }

    private Image chooseMindImage(MindMapNode node){
        GuessType pit = node.pit;
        GuessType wampus = node.wampus;
        GuessType gold = node.gold;

        if(pit == GuessType.HAVE) return imgPit;
        if(wampus == GuessType.HAVE) return imgWampus;
        if(gold == GuessType.HAVE) return imgGold;

        if(pit == GuessType.MAYBE && wampus == GuessType.MAYBE) return imgGuessWampusPit;
        if(pit == GuessType.MAYBE && gold == GuessType.MAYBE) return imgGuessGoldPit;
        if(wampus == GuessType.MAYBE) return imgGuessWampus;
        if(gold == GuessType.MAYBE) return imgGuessGold;
        if(pit == GuessType.MAYBE) return imgGuessPit;

        return null;
    }

    private Image loadImage(String resourcePath){
        var stream = getClass().getResourceAsStream(resourcePath);
        if(stream == null){
            System.err.println("Image not found: " + resourcePath);
            return null;
        }
        return new Image(stream);
    }
}
