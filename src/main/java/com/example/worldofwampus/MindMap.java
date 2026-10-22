package com.example.worldofwampus;

import java.util.*;

public class MindMap {
    private Map<MindMapNode, List<MindMapNode>> children;
    private Map<MindMapNode, List<MindMapNode>> parents;
    MindMapNode wampus = null;
    MindMapNode gold = null;

    MindMap(){
        this.children = new HashMap<>();
        this.parents = new HashMap<>();
    }

    void addNode(MindMapNode node){
        this.children.putIfAbsent(node, new ArrayList<>());
        this.parents.putIfAbsent(node, new ArrayList<>());
    }

    void addLink(MindMapNode parent, MindMapNode child){
        addNode(parent);
        addNode(child);
        children.get(parent).add(child);
        parents.get(child).add(parent);
    }

    List<MindMapNode> getChildren(MindMapNode node) {
        return children.getOrDefault(node, null);
    }

    List<MindMapNode> getParents(MindMapNode node) {
        return parents.getOrDefault(node, null);
    }

    void proceed(MindMapNode node, Environment env){
        List<MindMapNode> parents = getParents(node);
        List<int[]> available = env.getAvail(node.y, node.x);
        int pitsGC = 0, wampusGC = 0, goldGC = 0;
        for (MindMapNode parent: parents){
            EnumMap<EnvObjectType, EnvObject> current = env.getObject(parent.y, parent.x);
            if (current.get(EnvObjectType.SMELL) != null) pitsGC++;
            if (current.get(EnvObjectType.STENCH) != null) wampusGC++;
            if (current.get(EnvObjectType.GLITTER) != null) goldGC++;
        }
        if (available.size() == pitsGC){
            node.setGuess(EnvObjectType.PIT, GuessType.HAVE);
            node.setGuess(EnvObjectType.WAMPUS, GuessType.HAVENT);
            node.setGuess(EnvObjectType.GOLD, GuessType.HAVENT);
        }
        else if (available.size() == wampusGC){
            node.setGuess(EnvObjectType.PIT, GuessType.HAVENT);
            node.setGuess(EnvObjectType.WAMPUS, GuessType.HAVE);
            node.setGuess(EnvObjectType.GOLD, GuessType.HAVENT);
            this.wampus = node;
        }
        else if (available.size() == goldGC){
            node.setGuess(EnvObjectType.PIT, GuessType.HAVENT);
            node.setGuess(EnvObjectType.WAMPUS, GuessType.HAVENT);
            node.setGuess(EnvObjectType.GOLD, GuessType.HAVE);
            this.gold = node;
        }
        else if (parents.size() == available.size()-1){
            for (int i = 0; i < available.size(); i++){
                int[] point = available.get(i);
                for (MindMapNode parent: parents){
                    if (parent.y == point[0] && parent.x == point[1]) available.remove(i);
                }
            }
            MindMapNode probe = getNode(available.getFirst()[0], available.getFirst()[1]);
            if (probe != null){
                if (available.size()-1 == pitsGC){
                    node.setGuess(EnvObjectType.PIT, GuessType.HAVE);
                    node.setGuess(EnvObjectType.WAMPUS, GuessType.HAVENT);
                    node.setGuess(EnvObjectType.GOLD, GuessType.HAVENT);
                }
                else if (available.size()-1 == wampusGC){
                    node.setGuess(EnvObjectType.PIT, GuessType.HAVENT);
                    node.setGuess(EnvObjectType.WAMPUS, GuessType.HAVE);
                    node.setGuess(EnvObjectType.GOLD, GuessType.HAVENT);
                    this.wampus = node;
                }
                else if (available.size()-1 == goldGC){
                    node.setGuess(EnvObjectType.PIT, GuessType.HAVENT);
                    node.setGuess(EnvObjectType.WAMPUS, GuessType.HAVENT);
                    node.setGuess(EnvObjectType.GOLD, GuessType.HAVE);
                    this.gold = node;
                }
            }
        }
    }

    MindMapNode getNode(int y, int x) {
        MindMapNode probe = new MindMapNode(y, x);
        if (!children.containsKey(probe)) return null;
        for (MindMapNode key : children.keySet()) {
            if (key.equals(probe)) return key;
        }
        return null;
    }

    Map<MindMapNode, List<MindMapNode>> getChildren(){return this.children;}
    Map<MindMapNode, List<MindMapNode>> getParents(){return this.parents;}
}
