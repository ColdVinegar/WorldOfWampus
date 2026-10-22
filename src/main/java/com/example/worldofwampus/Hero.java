package com.example.worldofwampus;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Random;

public class Hero {
    private int y;
    private int x;
    private MindMap mind;
    private Random random = new Random();
    boolean arrow = true;

    Hero(int y, int x){
        this.y = y;
        this.x = x;
        this.mind = new MindMap();
    }

    void step(Environment env){
        List<int[]> available = env.getAvail(this.y, this.x);
        MindMapNode wampus = null;
        MindMapNode gold = null;
        for (int i = 0; i < available.size(); i++){
            int y = available.get(i)[0], x = available.get(i)[1];
            MindMapNode current = mind.getNode(y, x);
            if (current == null) continue;
            EnumMap<EnvObjectType, GuessType> guesses = current.getGuesses();
            if (guesses.get(EnvObjectType.WAMPUS) == GuessType.HAVE){
                wampus = mind.getNode(y, x);
                break;
            }
            if (guesses.get(EnvObjectType.GOLD) == GuessType.HAVE){
                gold = mind.getNode(y, x);
                break;
            }
            if (guesses.get(EnvObjectType.PIT) == GuessType.MAYBE || guesses.get(EnvObjectType.PIT) == GuessType.HAVE
            || guesses.get(EnvObjectType.WAMPUS) == GuessType.MAYBE || guesses.get(EnvObjectType.GOLD) == GuessType.MAYBE){
                available.remove(i);
            }
        }
        if (wampus != null && arrow){ //todo respawn gold
            arrow = false;
            env.removeObject(EnvObjectType.WAMPUS, wampus.y, wampus.x);
            return;
        }
        if (gold != null && !arrow){
            env.removeObject(EnvObjectType.GOLD, gold.y, gold.x);
            return;
        }
        int choice = random.nextInt(available.size());
        this.y = available.get(choice)[0];
        this.x = available.get(choice)[1];
        List<MindMapNode> nodesToProceed = sniff(this.y, this.x, env);
        for (MindMapNode node: nodesToProceed) mind.proceed(node, env);
        return;
    }

    private List<MindMapNode> sniff(int y, int x, Environment env){
        List<MindMapNode> nodesToProceed = new ArrayList<>();
        EnumMap<EnvObjectType, EnvObject> node = env.getObject(y, x);
        List<int[]> available = env.getAvail(y, x);
        int directions = available.size();
        List<int[]> pitsOn3 = new ArrayList<>();
        List<int[]> wampusOn3 = new ArrayList<>();
        List<int[]> goldOn3 = new ArrayList<>();
        for (int i = 0; i < available.size(); i++){
            int pY = available.get(i)[0], pX = available.get(i)[1];
            MindMapNode current = mind.getNode(pY, pX);
            if (current == null) continue;;
            EnumMap<EnvObjectType, GuessType> guesses = current.getGuesses();
            switch (getCase(node)){
                case 1:{
                    if (guesses.get(EnvObjectType.GOLD) == GuessType.HAVE || guesses.get(EnvObjectType.WAMPUS) == GuessType.HAVE
                            || guesses.get(EnvObjectType.PIT) == GuessType.HAVE || guesses.get(EnvObjectType.PIT) == GuessType.HAVENT){
                        available.remove(i);
                    }
                    break;
                }
                case 2:{
                    if (guesses.get(EnvObjectType.GOLD) == GuessType.HAVE || guesses.get(EnvObjectType.PIT) == GuessType.HAVE
                            || guesses.get(EnvObjectType.WAMPUS) == GuessType.HAVE || guesses.get(EnvObjectType.WAMPUS) == GuessType.HAVENT){
                        available.remove(i);
                    }
                    break;
                }
                case 3:{
                    if (guesses.get(EnvObjectType.PIT) == GuessType.HAVE || guesses.get(EnvObjectType.WAMPUS) == GuessType.HAVE
                            || guesses.get(EnvObjectType.GOLD) == GuessType.HAVE || guesses.get(EnvObjectType.GOLD) == GuessType.HAVENT){
                        available.remove(i);
                    }
                    break;
                }
                case 4:{
                    if (guesses.get(EnvObjectType.WAMPUS) == GuessType.HAVENT || guesses.get(EnvObjectType.PIT) == GuessType.HAVENT
                            || (directions == 4 && guesses.get(EnvObjectType.WAMPUS) == GuessType.HAVE) || (directions == 4 && guesses.get(EnvObjectType.PIT) == GuessType.HAVE)){
                        available.remove(i);
                    }
                    if (directions == 3 && guesses.get(EnvObjectType.PIT) == GuessType.HAVE) pitsOn3.add(available.get(i));
                    if (directions == 3 && guesses.get(EnvObjectType.WAMPUS) == GuessType.HAVE) wampusOn3.add(available.get(i));
                    break;
                }
                case 5:{
                    if (guesses.get(EnvObjectType.GOLD) == GuessType.HAVENT || guesses.get(EnvObjectType.PIT) == GuessType.HAVENT
                            || (directions == 4 && guesses.get(EnvObjectType.GOLD) == GuessType.HAVE) || (directions == 4 && guesses.get(EnvObjectType.PIT) == GuessType.HAVE)){
                        available.remove(i);
                    }
                    if (directions == 3 && guesses.get(EnvObjectType.PIT) == GuessType.HAVE) pitsOn3.add(available.get(i));
                    if (directions == 3 && guesses.get(EnvObjectType.GOLD) == GuessType.HAVE) goldOn3.add(available.get(i));
                    break;
                }
            }
        }
        for (int[] point: available){
            MindMapNode probe = mind.getNode(point[0], point[1]);
            if (probe == null) {
                MindMapNode newNode = new MindMapNode(point[0], point[1]);
                switch (getCase(node)){
                    case 1:{
                        if (available.size() == 1)newNode.setGuess(EnvObjectType.PIT, GuessType.HAVE);
                        else newNode.setGuess(EnvObjectType.PIT, GuessType.MAYBE);
                        newNode.setGuess(EnvObjectType.WAMPUS, GuessType.HAVENT);
                        newNode.setGuess(EnvObjectType.GOLD, GuessType.HAVENT);
                        break;
                    }
                    case 2:{
                        if (available.size() == 1){
                            newNode.setGuess(EnvObjectType.WAMPUS, GuessType.HAVE);
                            mind.wampus = newNode;
                        }
                        else newNode.setGuess(EnvObjectType.WAMPUS, GuessType.MAYBE);
                        newNode.setGuess(EnvObjectType.PIT, GuessType.HAVENT);
                        newNode.setGuess(EnvObjectType.GOLD, GuessType.HAVENT);
                        break;
                    }
                    case 3:{
                        if (available.size() == 1){
                            newNode.setGuess(EnvObjectType.GOLD, GuessType.HAVE);
                            mind.gold = newNode;
                        }
                        else newNode.setGuess(EnvObjectType.GOLD, GuessType.MAYBE);
                        newNode.setGuess(EnvObjectType.PIT, GuessType.HAVENT);
                        newNode.setGuess(EnvObjectType.WAMPUS, GuessType.HAVENT);
                        break;
                    }
                    case 4:{
                        if (directions == 3 && (!pitsOn3.isEmpty() || !wampusOn3.isEmpty())){
                            if (!pitsOn3.isEmpty()){
                                if ((newNode.y == pitsOn3.getFirst()[0] && newNode.x == pitsOn3.getFirst()[1])
                                        || (newNode.y == pitsOn3.getLast()[0] && newNode.x == pitsOn3.getLast()[1])){
                                    newNode.setGuess(EnvObjectType.PIT, GuessType.HAVE);
                                    newNode.setGuess(EnvObjectType.WAMPUS, GuessType.HAVENT);
                                }
                                else{
                                    newNode.setGuess(EnvObjectType.PIT, GuessType.HAVENT);
                                    newNode.setGuess(EnvObjectType.WAMPUS, GuessType.HAVE);
                                    mind.wampus = newNode;
                                }
                            }
                            else {
                                if (newNode.y == wampusOn3.getFirst()[0] && newNode.x == wampusOn3.getFirst()[1]){
                                    newNode.setGuess(EnvObjectType.PIT, GuessType.HAVENT);
                                    newNode.setGuess(EnvObjectType.WAMPUS, GuessType.HAVE);
                                    mind.wampus = newNode;
                                }
                                else{
                                    newNode.setGuess(EnvObjectType.PIT, GuessType.HAVE);
                                    newNode.setGuess(EnvObjectType.WAMPUS, GuessType.HAVENT);
                                }
                            }
                        }
                        else {
                            newNode.setGuess(EnvObjectType.PIT, GuessType.MAYBE);
                            newNode.setGuess(EnvObjectType.WAMPUS, GuessType.MAYBE);
                        }
                        newNode.setGuess(EnvObjectType.GOLD, GuessType.HAVENT);
                        break;
                    }
                    case 5:{
                        if (directions == 3 && (!pitsOn3.isEmpty() || !goldOn3.isEmpty())){
                            if (!pitsOn3.isEmpty()){
                                if ((newNode.y == pitsOn3.getFirst()[0] && newNode.x == pitsOn3.getFirst()[1])
                                        || (newNode.y == pitsOn3.getLast()[0] && newNode.x == pitsOn3.getLast()[1])){
                                    newNode.setGuess(EnvObjectType.PIT, GuessType.HAVE);
                                    newNode.setGuess(EnvObjectType.GOLD, GuessType.HAVENT);
                                }
                                else{
                                    newNode.setGuess(EnvObjectType.PIT, GuessType.HAVENT);
                                    newNode.setGuess(EnvObjectType.GOLD, GuessType.HAVE);
                                    mind.gold = newNode;
                                }
                            }
                            else {
                                if (newNode.y == goldOn3.getFirst()[0] && newNode.x == goldOn3.getFirst()[1]){
                                    newNode.setGuess(EnvObjectType.PIT, GuessType.HAVENT);
                                    newNode.setGuess(EnvObjectType.GOLD, GuessType.HAVE);
                                    mind.gold = newNode;
                                }
                                else{
                                    newNode.setGuess(EnvObjectType.PIT, GuessType.HAVE);
                                    newNode.setGuess(EnvObjectType.GOLD, GuessType.HAVENT);
                                }
                            }
                        }
                        else {
                            newNode.setGuess(EnvObjectType.PIT, GuessType.MAYBE);
                            newNode.setGuess(EnvObjectType.GOLD, GuessType.MAYBE);
                        }
                        newNode.setGuess(EnvObjectType.WAMPUS, GuessType.HAVENT);
                        break;
                    }
                    default:{
                        newNode.setGuess(EnvObjectType.PIT, GuessType.HAVENT);
                        newNode.setGuess(EnvObjectType.GOLD, GuessType.HAVENT);
                        newNode.setGuess(EnvObjectType.WAMPUS, GuessType.HAVENT);
                        mind.addNode(newNode);
                        continue;
                    }
                }
                mind.addNode(newNode);
                mind.addLink(mind.getNode(y, x), newNode);
                nodesToProceed.add(newNode);
            }
            else{
                switch (getCase(node)){
                    case 1:{
                        if (available.size() == 1) probe.setGuess(EnvObjectType.PIT, GuessType.HAVE);
                        else probe.setGuess(EnvObjectType.PIT, GuessType.MAYBE);
                        probe.setGuess(EnvObjectType.WAMPUS, GuessType.HAVENT);
                        probe.setGuess(EnvObjectType.GOLD, GuessType.HAVENT);
                        break;
                    }
                    case 2:{
                        if (available.size() == 1){
                            probe.setGuess(EnvObjectType.WAMPUS, GuessType.HAVE);
                            mind.wampus = probe;
                        }
                        else probe.setGuess(EnvObjectType.WAMPUS, GuessType.MAYBE);
                        probe.setGuess(EnvObjectType.PIT, GuessType.HAVENT);
                        probe.setGuess(EnvObjectType.GOLD, GuessType.HAVENT);
                        break;
                    }
                    case 3:{
                        if (available.size() == 1){
                            probe.setGuess(EnvObjectType.GOLD, GuessType.HAVE);
                            mind.gold = probe;
                        }
                        else probe.setGuess(EnvObjectType.GOLD, GuessType.MAYBE);
                        probe.setGuess(EnvObjectType.PIT, GuessType.HAVENT);
                        probe.setGuess(EnvObjectType.WAMPUS, GuessType.HAVENT);
                        break;
                    }
                    case 4:{
                        if (directions == 3 && (!pitsOn3.isEmpty() || !wampusOn3.isEmpty())){
                            if (!pitsOn3.isEmpty()){
                                if ((probe.y == pitsOn3.getFirst()[0] && probe.x == pitsOn3.getFirst()[1])
                                        || (probe.y == pitsOn3.getLast()[0] && probe.x == pitsOn3.getLast()[1])){
                                    probe.setGuess(EnvObjectType.PIT, GuessType.HAVE);
                                    probe.setGuess(EnvObjectType.WAMPUS, GuessType.HAVENT);
                                }
                                else{
                                    probe.setGuess(EnvObjectType.PIT, GuessType.HAVENT);
                                    probe.setGuess(EnvObjectType.WAMPUS, GuessType.HAVE);
                                    mind.wampus = probe;
                                }
                            }
                            else {
                                if (probe.y == wampusOn3.getFirst()[0] && probe.x == wampusOn3.getFirst()[1]){
                                    probe.setGuess(EnvObjectType.PIT, GuessType.HAVENT);
                                    probe.setGuess(EnvObjectType.WAMPUS, GuessType.HAVE);
                                    mind.wampus = probe;
                                }
                                else{
                                    probe.setGuess(EnvObjectType.PIT, GuessType.HAVE);
                                    probe.setGuess(EnvObjectType.WAMPUS, GuessType.HAVENT);
                                }
                            }
                        }
                        else {
                            probe.setGuess(EnvObjectType.PIT, GuessType.MAYBE);
                            probe.setGuess(EnvObjectType.WAMPUS, GuessType.MAYBE);
                        }
                        probe.setGuess(EnvObjectType.GOLD, GuessType.HAVENT);
                        break;
                    }
                    case 5:{
                        if (directions == 3 && (!pitsOn3.isEmpty() || !goldOn3.isEmpty())){
                            if (!pitsOn3.isEmpty()){
                                if ((probe.y == pitsOn3.getFirst()[0] && probe.x == pitsOn3.getFirst()[1])
                                        || (probe.y == pitsOn3.getLast()[0] && probe.x == pitsOn3.getLast()[1])){
                                    probe.setGuess(EnvObjectType.PIT, GuessType.HAVE);
                                    probe.setGuess(EnvObjectType.GOLD, GuessType.HAVENT);
                                }
                                else{
                                    probe.setGuess(EnvObjectType.PIT, GuessType.HAVENT);
                                    probe.setGuess(EnvObjectType.GOLD, GuessType.HAVE);
                                    mind.gold = probe;
                                }
                            }
                            else {
                                if (probe.y == goldOn3.getFirst()[0] && probe.x == goldOn3.getFirst()[1]){
                                    probe.setGuess(EnvObjectType.PIT, GuessType.HAVENT);
                                    probe.setGuess(EnvObjectType.GOLD, GuessType.HAVE);
                                    mind.gold = probe;
                                }
                                else{
                                    probe.setGuess(EnvObjectType.PIT, GuessType.HAVE);
                                    probe.setGuess(EnvObjectType.GOLD, GuessType.HAVENT);
                                }
                            }
                        }
                        else {
                            probe.setGuess(EnvObjectType.PIT, GuessType.MAYBE);
                            probe.setGuess(EnvObjectType.GOLD, GuessType.MAYBE);
                        }
                        probe.setGuess(EnvObjectType.WAMPUS, GuessType.HAVENT);
                        break;
                    }
                    default:{
                        probe.setGuess(EnvObjectType.PIT, GuessType.HAVENT);
                        probe.setGuess(EnvObjectType.GOLD, GuessType.HAVENT);
                        probe.setGuess(EnvObjectType.WAMPUS, GuessType.HAVENT);
                        continue;
                    }
                }
                mind.addLink(mind.getNode(y, x), probe);
                nodesToProceed.add(probe);
            }
        }
        return nodesToProceed;
    }
    
    private int getCase(EnumMap<EnvObjectType, EnvObject> node){
        if (node.containsKey(EnvObjectType.SMELL) && !(node.containsKey(EnvObjectType.STENCH)) && !(node.containsKey(EnvObjectType.GLITTER))){
            return 1; // Have only SMELL -> only PIT near
        } else if (node.containsKey(EnvObjectType.STENCH) && !(node.containsKey(EnvObjectType.SMELL))) {
            return 2; // Have only STENCH -> only WAMPUS near
        } else if (node.containsKey(EnvObjectType.GLITTER) && !(node.containsKey(EnvObjectType.SMELL))) {
            return 3; // Have only GLITTER -> only GOLD near
        } else if (node.containsKey(EnvObjectType.STENCH) && node.containsKey(EnvObjectType.SMELL)) {
            return 4; // Have STENCH and SMELL -> WAMPUS and PIT near
        } else if (node.containsKey(EnvObjectType.GLITTER) && node.containsKey(EnvObjectType.SMELL)) {
            return 5; // Have GLITTER and SMELL -> GOLD and PIT near
        }
        return 0; // Have nothing near
    }

    int getY(){return this.y;}
    int getX(){return this.x;}

    public MindMap getMind(){return mind;}
}
