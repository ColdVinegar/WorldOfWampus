package com.example.worldofwampus;

import java.util.EnumMap;

public class MindMapNode {
    final int y;
    final int x;
    GuessType pit = null;
    GuessType wampus = null;
    GuessType gold = null;

    MindMapNode(int y, int x){
        this.y = y;
        this.x = x;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MindMapNode n)) return false;
        return y == n.y && x == n.x;
    }

    @Override
    public int hashCode() {
        return 31 * y + x;
    }

    void setGuess(EnvObjectType type, GuessType guess){
        switch (type){
            case PIT -> this.pit = guess;
            case WAMPUS -> this.wampus = guess;
            case GOLD -> this.gold = guess;
        }
    }

    EnumMap<EnvObjectType, GuessType> getGuesses(){
        EnumMap<EnvObjectType, GuessType> map = new EnumMap<>(EnvObjectType.class);
        map.put(EnvObjectType.PIT, this.pit);
        map.put(EnvObjectType.WAMPUS, this.wampus);
        map.put(EnvObjectType.GOLD, this.gold);
        return map;
    }
}
