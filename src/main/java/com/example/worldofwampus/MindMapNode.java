package com.example.worldofwampus;

import java.util.EnumMap;

public class MindMapNode{
    final int y;
    final int x;

    GuessType pit = null;
    GuessType wampus = null;
    GuessType gold = null;

    private boolean visited = false;
    private boolean stench = false;
    private boolean breeze = false;
    private boolean glitter = false;
    private boolean bump = false;
    private boolean scream = false;

    MindMapNode(int y, int x){
        this.y = y;
        this.x = x;
    }

    void setObservation(boolean stench, boolean breeze, boolean glitter,
                         boolean bump, boolean scream){
        this.visited = true;
        this.stench = stench;
        this.breeze = breeze;
        this.glitter = glitter;
        this.bump = bump;
        this.scream = scream;
    }

    boolean isVisited(){ return visited; }
    boolean hasStench(){ return stench; }
    boolean hasBreeze(){ return breeze; }
    boolean hasGlitter(){ return glitter; }
    boolean hasBump(){ return bump; }
    boolean hasScream(){ return scream; }

    @Override
    public boolean equals(Object o){
        if(this == o) return true;
        if(!(o instanceof MindMapNode n)) return false;
        return y == n.y && x == n.x;
    }

    @Override
    public int hashCode(){
        return 31 * y + x;
    }

    void setGuess(EnvObjectType type, GuessType guess){
        switch(type){
            case PIT -> this.pit = guess;
            case WAMPUS -> this.wampus = guess;
            case GOLD -> this.gold = guess;
            default ->{ }
        }
    }

    GuessType getGuess(EnvObjectType type){
        return switch(type){
            case PIT -> pit;
            case WAMPUS -> wampus;
            case GOLD -> gold;
            default -> null;
        };
    }

    EnumMap<EnvObjectType, GuessType> getGuesses(){
        EnumMap<EnvObjectType, GuessType> map = new EnumMap<>(EnvObjectType.class);
        map.put(EnvObjectType.PIT, this.pit);
        map.put(EnvObjectType.WAMPUS, this.wampus);
        map.put(EnvObjectType.GOLD, this.gold);
        return map;
    }
}
