package com.example.worldofwampus;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Random;

public class Environment {
    private int height;
    private int width;
    private EnumMap<EnvObjectType, EnvObject>[][] world;
    private Random random = new Random();

    Environment(int h, int w){
        this.height = h;
        this.width = w;
        this.world = (EnumMap<EnvObjectType, EnvObject>[][]) new EnumMap[h][w];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                world[y][x] = new EnumMap<>(EnvObjectType.class);
            }
        }
    }

    void spawnObject(EnvObjectType type, int y, int x){
        world[y][x].put(type, new EnvObject(type));
        if (type == EnvObjectType.GOLD) world[y][x].put(EnvObjectType.GLITTER, new EnvObject(EnvObjectType.GLITTER));
        EnvObjectType childType = switch (type){
            case WAMPUS -> EnvObjectType.STENCH;
            case PIT -> EnvObjectType.SMELL;
            default -> null;
        };
        if (childType != null) {
            for (int i = y - 1; i <= y + 1; i++) {
                for (int j = x - 1; j <= x + 1; j++) {
                    if ((i == y && j != x) || (i != y && j == x)) {
                        if (0 <= i && i < this.height && 0 <= j && j < this.width) {
                            spawnObject(childType, i, j);
                        }
                    }
                }
            }
        }
    }

    void removeObject(EnvObjectType type, int y, int x){
        world[y][x].remove(type);
        EnvObjectType childType = null;
        switch (type){
            case WAMPUS: childType = EnvObjectType.STENCH;
            case PIT: childType = EnvObjectType.SMELL;
        }
        if (childType != null) {
            for (int i = y - 1; i <= y + 1; i++) {
                for (int j = x - 1; j <= x + 1; j++) {
                    if ((i == y && j != x) || (i != y && j == x)) {
                        if (0 <= i && i < this.height && 0 <= j && j < this.width) {
                            removeObject(childType, i, j);
                        }
                    }
                }
            }
        }
    }

    void removeAll(int y, int x){
        world[y][x].clear();
    }

    void generatePits(int count, int[] heroPos){
        for (int c = 0; c < count; c++){
            int x = 0, y = 0;
            boolean canSpawn;
            do{
                canSpawn = true;
                x = random.nextInt(this.width);
                y = random.nextInt(this.height);
                for (int i = y - 1; i <= y + 1; i++) {
                    for (int j = x - 1; j <= x + 1; j++) {
                        if (i == heroPos[0] && j == heroPos[1]){
                            canSpawn = false;
                            break;
                        }
                        if ((i == y && j != x) || (i != y && j == x)) {
                            if (0 <= i && i < this.height && 0 <= j && j < this.width) {
                                EnumMap<EnvObjectType, EnvObject> node = getObject(i, j);
                                if (node.get(EnvObjectType.WAMPUS) != null || node.get(EnvObjectType.GOLD) != null || node.get(EnvObjectType.PIT) != null) canSpawn = false;
                            }
                        }
                    }
                }
            } while (!canSpawn);
            spawnObject(EnvObjectType.PIT, y, x);
        }
    }

    void spawnWampus(int[] heroPos){
        int x = 0, y = 0;
        boolean canSpawn;
        do{
            canSpawn = true;
            x = random.nextInt(this.width);
            y = random.nextInt(this.height);
            if (y == heroPos[0] && x == heroPos[1]) {
                canSpawn = false;
            }
        } while (!canSpawn);
        spawnObject(EnvObjectType.WAMPUS, y, x);

        List<int[]> available = getAvail(y, x);

        int choice = random.nextInt(available.size());
        int[] goldPos = available.get(choice);
        spawnObject(EnvObjectType.GOLD, goldPos[0], goldPos[1]);
    }

    List<int[]> getAvail(int y, int x){
        List<int[]> available = new ArrayList<>();

        for (int i = y - 1; i <= y + 1; i++) {
            for (int j = x - 1; j <= x + 1; j++) {
                if ((i == y && j != x) || (i != y && j == x)) {
                    if (0 <= i && i < this.height && 0 <= j && j < this.width) {
                        available.add(new int[]{i, j});
                    }
                }
            }
        }
        return available;
    }

    int getHeight() {return this.height;}
    int getWidth() {return this.width;}
    EnumMap<EnvObjectType, EnvObject> getObject(int y, int x) {return world[y][x];}
}
