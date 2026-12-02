package com.example.worldofwampus;

import java.util.*;

public class MindMap{
    private final Map<MindMapNode, List<MindMapNode>> children = new LinkedHashMap<>();
    private final Map<MindMapNode, List<MindMapNode>> parents = new LinkedHashMap<>();

    MindMapNode wampus = null;
    MindMapNode gold = null;

    MindMap(){ }

    void addNode(MindMapNode node){
        children.putIfAbsent(node, new ArrayList<>());
        parents.putIfAbsent(node, new ArrayList<>());
    }

    void addLink(MindMapNode parent, MindMapNode child){
        addNode(parent);
        addNode(child);
        if(!children.get(parent).contains(child)) children.get(parent).add(child);
        if(!parents.get(child).contains(parent)) parents.get(child).add(parent);
    }

    void removeAllLinks(){
        for(List<MindMapNode> list : children.values()) list.clear();
        for(List<MindMapNode> list : parents.values()) list.clear();
    }

    List<MindMapNode> getChildren(MindMapNode node){
        return children.getOrDefault(node, Collections.emptyList());
    }

    List<MindMapNode> getParents(MindMapNode node){
        return parents.getOrDefault(node, Collections.emptyList());
    }

    MindMapNode getNode(int y, int x){
        MindMapNode probe = new MindMapNode(y, x);
        if(!children.containsKey(probe)) return null;
        for(MindMapNode key : children.keySet()){
            if(key.equals(probe)) return key;
        }
        return null;
    }

    MindMapNode getOrCreateNode(int y, int x){
        MindMapNode node = getNode(y, x);
        if(node == null){
            node = new MindMapNode(y, x);
            addNode(node);
        }
        return node;
    }

    void observe(int y, int x, boolean stench, boolean breeze, boolean glitter,
                 boolean bump, boolean scream){
        MindMapNode node = getOrCreateNode(y, x);
        node.setObservation(stench, breeze, glitter, bump, scream);
        node.setGuess(EnvObjectType.PIT, GuessType.HAVENT);
        node.setGuess(EnvObjectType.WAMPUS, GuessType.HAVENT);
        node.setGuess(EnvObjectType.GOLD,
                glitter ? GuessType.HAVE : GuessType.HAVENT);
        if(glitter) gold = node;
    }

    void setGuess(int y, int x, EnvObjectType type, GuessType guess){
        getOrCreateNode(y, x).setGuess(type, guess);
    }

    Map<MindMapNode, List<MindMapNode>> getChildren(){ return children; }
    Map<MindMapNode, List<MindMapNode>> getParents(){ return parents; }

    Collection<MindMapNode> getNodes(){ return children.keySet(); }

    void rebuildLinks(Set<MindMapNode> visited, Set<MindMapNode> frontier){
        removeAllLinks();
        for(MindMapNode a : visited){
            for(MindMapNode b : frontier){
                if(Math.abs(a.y - b.y) + Math.abs(a.x - b.x) == 1){
                    addLink(a, b);
                }
            }
            for(MindMapNode b : visited){
                if(a != b && Math.abs(a.y - b.y) + Math.abs(a.x - b.x) == 1){
                    addLink(a, b);
                }
            }
        }
    }
}
