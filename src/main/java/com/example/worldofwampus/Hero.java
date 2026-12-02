package com.example.worldofwampus;

import java.util.*;

public class Hero{
    private int y;
    private int x;
    private final int startY;
    private final int startX;
    private final MindMap mind;

    boolean arrow = true;
    private boolean hasGold = false;
    private int direction = 1;

    private final Set<Pos> visited = new HashSet<>();
    private final Map<Pos, Observation> observations = new HashMap<>();

    private final Set<Pos> safe = new HashSet<>();
    private final Set<Pos> pits = new HashSet<>();
    private final Set<Pos> notPits = new HashSet<>();

    private Pos wampus = null;
    private final Set<Pos> possibleWampus = new HashSet<>();
    private Pos gold = null;
    private boolean wampusDead = false;
    private final Set<Pos> goldSearchCandidates = new LinkedHashSet<>();

    private int worldHeight = 1;
    private int worldWidth = 1;

    private record Pos(int y, int x){
        int manhattan(Pos other){
            return Math.abs(y - other.y) + Math.abs(x - other.x);
        }
    }

    private record Observation(boolean stench, boolean breeze, boolean glitter,
                               boolean bump, boolean scream){}

    private record Clause(Set<Pos> cells){}

    Hero(int y, int x){
        this.y = y;
        this.x = x;
        this.startY = y;
        this.startX = x;
        this.mind = new MindMap();
        Pos start = new Pos(y, x);
        safe.add(start);
        notPits.add(start);
        mind.getOrCreateNode(y, x);
    }

    void step(Environment env){
        worldHeight = env.getHeight();
        worldWidth = env.getWidth();

        observeCurrent(env);
        recomputeKnowledge();

        Pos current = pos();

        if(hasGold && current.y == startY && current.x == startX) return;

        if(hasGold){
            moveOnShortestSafePath(new Pos(startY, startX), env);
            return;
        }

        if(wampus != null){
            goldSearchCandidates.clear();
            goldSearchCandidates.addAll(allNeighbors(wampus));

            if(!wampusDead){
                if(current.manhattan(wampus) == 1 && arrow){
                    shootWampus(env, wampus);
                    recomputeKnowledge();
                    return;
                }

                List<Pos> path = shortestPathToAdjacent(current, wampus);
                if(path.size() > 1){
                    moveTo(path.get(1), env);
                    return;
                }
            }

            Pos goldCandidate = nearestGoldCandidate(current);
            if(goldCandidate != null){
                List<Pos> path = shortestGoldSearchPath(current, goldCandidate);
                if(path.size() > 1){
                    moveTo(path.get(1), env);
                    return;
                }
            }
            return;
        }

        Pos frontier = nearestSafeFrontier(current);
        if(frontier != null){
            List<Pos> path = shortestPath(current, frontier, true, true);
            if(path.size() > 1){
                moveTo(path.get(1), env);
                return;
            }
        }
    }

    private void observeCurrent(Environment env){
        Pos p = pos();
        if(visited.contains(p)) return;

        EnumMap<EnvObjectType, EnvObject> cell = env.getObject(y, x);
        boolean stench = cell.containsKey(EnvObjectType.STENCH);
        boolean breeze = cell.containsKey(EnvObjectType.SMELL);
        boolean glitter = cell.containsKey(EnvObjectType.GLITTER);

        Observation observation = new Observation(stench, breeze, glitter, false, false);
        observations.put(p, observation);
        visited.add(p);
        safe.add(p);
        notPits.add(p);

        mind.observe(y, x, stench, breeze, glitter, false, false);

        if(glitter){
            gold = p;
            hasGold = true;
            mind.gold = mind.getOrCreateNode(y, x);
            mind.setGuess(y, x, EnvObjectType.GOLD, GuessType.HAVE);
            env.removeObject(EnvObjectType.GOLD, y, x);
            env.removeObject(EnvObjectType.GLITTER, y, x);
        }
    }

    private void recomputeKnowledge(){
        solvePitsExactly();
        solveWampusExactly();
        rebuildMindMap();
    }

    private void solvePitsExactly(){
        Set<Pos> forcedPit = new HashSet<>(pits);
        Set<Pos> forcedSafe = new HashSet<>(notPits);
        List<Clause> clauses = new ArrayList<>();

        for(Map.Entry<Pos, Observation> entry : observations.entrySet()){
            Pos cell = entry.getKey();
            Observation o = entry.getValue();
            Set<Pos> neighbors = new LinkedHashSet<>(allNeighbors(cell));

            if(!o.breeze){
                forcedSafe.addAll(neighbors);
                continue;
            }

            neighbors.removeAll(forcedSafe);
            if(neighbors.stream().anyMatch(forcedPit::contains)) continue;
            if(!neighbors.isEmpty()) clauses.add(new Clause(neighbors));
        }

        for(Pos pit : forcedPit) forcedSafe.addAll(allNeighbors(pit));
        forcedSafe.removeAll(forcedPit);

        Set<Pos> variables = new LinkedHashSet<>();
        for(Clause clause : clauses) variables.addAll(clause.cells());
        variables.removeAll(forcedPit);
        variables.removeAll(forcedSafe);

        List<Set<Pos>> components = constraintComponents(variables, clauses);
        Set<Pos> newlyPit = new HashSet<>(forcedPit);
        Set<Pos> newlySafe = new HashSet<>(forcedSafe);

        for(Set<Pos> component : components){
            List<Clause> localClauses = clauses.stream()
                    .filter(c -> c.cells().stream().anyMatch(component::contains))
                    .toList();

            Map<Pos, Boolean> forced = new HashMap<>();
            for(Pos p : component) forced.put(p, null);

            for(Pos p : component){
                boolean canPit = satisfiable(component, localClauses, p, true, forcedPit, forcedSafe);
                boolean canSafe = satisfiable(component, localClauses, p, false, forcedPit, forcedSafe);
                if(canPit && !canSafe) newlyPit.add(p);
                if(!canPit && canSafe) newlySafe.add(p);
            }
        }

        pits.clear();
        pits.addAll(newlyPit);
        notPits.clear();
        notPits.addAll(newlySafe);
        notPits.removeAll(pits);
        safe.clear();
        safe.addAll(notPits);
        safe.addAll(visited);
    }

    private List<Set<Pos>> constraintComponents(Set<Pos> variables, List<Clause> clauses){
        List<Set<Pos>> result = new ArrayList<>();
        Set<Pos> remaining = new HashSet<>(variables);

        while(!remaining.isEmpty()){
            Pos start = remaining.iterator().next();
            Set<Pos> component = new LinkedHashSet<>();
            ArrayDeque<Pos> queue = new ArrayDeque<>();
            queue.add(start);
            remaining.remove(start);

            while(!queue.isEmpty()){
                Pos p = queue.removeFirst();
                component.add(p);
                for(Clause clause : clauses){
                    if(!clause.cells().contains(p)) continue;
                    for(Pos q : clause.cells()){
                        if(remaining.remove(q)) queue.addLast(q);
                    }
                }
            }
            result.add(component);
        }
        return result;
    }

    private boolean satisfiable(Set<Pos> variables, List<Clause> clauses,
                                Pos forcedCell, boolean forcedValue,
                                Set<Pos> forcedPit, Set<Pos> forcedSafe){
        Map<Pos, Boolean> assignment = new HashMap<>();
        assignment.put(forcedCell, forcedValue);
        return pitDfs(new ArrayList<>(variables), clauses, assignment, forcedPit, forcedSafe);
    }

    private boolean pitDfs(List<Pos> variables, List<Clause> clauses,
                           Map<Pos, Boolean> assignment,
                           Set<Pos> forcedPit, Set<Pos> forcedSafe){
        for(Map.Entry<Pos, Boolean> e : assignment.entrySet()){
            if(e.getValue() && forcedSafe.contains(e.getKey())) return false;
            if(!e.getValue() && forcedPit.contains(e.getKey())) return false;
        }

        for(Map.Entry<Pos, Boolean> e : assignment.entrySet()){
            if(!e.getValue()) continue;
            for(Pos n : allNeighbors(e.getKey())){
                if(Boolean.TRUE.equals(assignment.get(n))) return false;
                if(forcedPit.contains(n)) return false;
            }
        }

        boolean allSatisfied = true;
        for(Clause clause : clauses){
            boolean satisfied = false;
            boolean unresolved = false;
            for(Pos p : clause.cells()){
                Boolean value = assignment.get(p);
                if(Boolean.TRUE.equals(value)){
                    satisfied = true;
                    break;
                }
                if(value == null) unresolved = true;
            }
            if(!satisfied && !unresolved) return false;
            if(!satisfied) allSatisfied = false;
        }
        if(allSatisfied) return true;

        Pos next = chooseBranchVariable(variables, clauses, assignment);
        if(next == null) return false;

        assignment.put(next, true);
        if(pitDfs(variables, clauses, assignment, forcedPit, forcedSafe)) return true;
        assignment.put(next, false);
        if(pitDfs(variables, clauses, assignment, forcedPit, forcedSafe)) return true;
        assignment.remove(next);
        return false;
    }

    private Pos chooseBranchVariable(List<Pos> variables, List<Clause> clauses,
                                     Map<Pos, Boolean> assignment){
        Pos best = null;
        int bestScore = -1;
        for(Pos p : variables){
            if(assignment.containsKey(p)) continue;
            int score = 0;
            for(Clause c : clauses) if(c.cells().contains(p)) score++;
            if(score > bestScore){
                bestScore = score;
                best = p;
            }
        }
        return best;
    }

    private void solveWampusExactly(){
        possibleWampus.clear();

        if(wampusDead){
            return;
        }

        Set<Pos> candidates = null;
        for(Map.Entry<Pos, Observation> entry : observations.entrySet()){
            Pos cell = entry.getKey();
            Observation o = entry.getValue();
            Set<Pos> local = new HashSet<>(allNeighbors(cell));

            if(o.stench){
                if(candidates == null) candidates = local;
                else candidates.retainAll(local);
            } else if(candidates != null){
                candidates.removeAll(local);
            }
        }

        if(candidates == null){
            wampus = null;
            return;
        }

        candidates.removeAll(visited);
        candidates.removeAll(pits);
        for(Pos pit : pits) candidates.removeAll(allNeighbors(pit));

        possibleWampus.addAll(candidates);
        wampus = candidates.size() == 1 ? candidates.iterator().next() : null;
        if(wampus != null){
            goldSearchCandidates.clear();
            goldSearchCandidates.addAll(allNeighbors(wampus));
        }
    }

    private void rebuildMindMap(){
        Set<MindMapNode> visitedNodes = new LinkedHashSet<>();
        Set<MindMapNode> frontierNodes = new LinkedHashSet<>();

        for(MindMapNode node : mind.getNodes()){
            node.setGuess(EnvObjectType.PIT, null);
            node.setGuess(EnvObjectType.WAMPUS, null);
            node.setGuess(EnvObjectType.GOLD, null);
            if(node.isVisited()) visitedNodes.add(node);
        }

        for(Pos p : visited){
            MindMapNode n = mind.getOrCreateNode(p.y, p.x);
            visitedNodes.add(n);
            n.setGuess(EnvObjectType.PIT, GuessType.HAVENT);
            n.setGuess(EnvObjectType.WAMPUS, GuessType.HAVENT);
            n.setGuess(EnvObjectType.GOLD,
                    p.equals(gold) ? GuessType.HAVE : GuessType.HAVENT);
        }

        for(Pos p : frontier()){
            MindMapNode n = mind.getOrCreateNode(p.y, p.x);
            frontierNodes.add(n);
        }

        for(Pos p : notPits){
            mind.setGuess(p.y, p.x, EnvObjectType.PIT, GuessType.HAVENT);
        }
        for(Pos p : pits){
            mind.setGuess(p.y, p.x, EnvObjectType.PIT, GuessType.HAVE);
        }
        for(Pos p : frontier()){
            if(!pits.contains(p) && !notPits.contains(p)){
                mind.setGuess(p.y, p.x, EnvObjectType.PIT, GuessType.MAYBE);
            }
        }

        if(wampus != null && !wampusDead){
            mind.setGuess(wampus.y, wampus.x, EnvObjectType.WAMPUS, GuessType.HAVE);
            mind.wampus = mind.getOrCreateNode(wampus.y, wampus.x);
        } else{
            for(Pos p : possibleWampus){
                if(!visited.contains(p) && !pits.contains(p)){
                    mind.setGuess(p.y, p.x, EnvObjectType.WAMPUS, GuessType.MAYBE);
                }
            }
        }
        if(wampusDead){
            for(MindMapNode n : mind.getNodes()){
                n.setGuess(EnvObjectType.WAMPUS, GuessType.HAVENT);
            }
        }

        if(gold != null){
            mind.gold = mind.getOrCreateNode(gold.y, gold.x);
            mind.setGuess(gold.y, gold.x, EnvObjectType.GOLD, GuessType.HAVE);
        }

        mind.rebuildLinks(visitedNodes, frontierNodes);
    }

    private Set<Pos> frontier(){
        Set<Pos> result = new LinkedHashSet<>();
        for(Pos p : visited){
            for(Pos n : allNeighbors(p)){
                if(!visited.contains(n)) result.add(n);
            }
        }
        return result;
    }

    private Pos nearestSafeFrontier(Pos from){
        Pos best = null;
        int bestDistance = Integer.MAX_VALUE;
        for(Pos p : frontier()){
            if(!isProvablySafe(p)) continue;
            List<Pos> path = shortestPath(from, p, true, true);
            if(path.size() > 1 && path.size() < bestDistance){
                best = p;
                bestDistance = path.size();
            }
        }
        return best;
    }

    private List<Pos> shortestGoldSearchPath(Pos start, Pos target){
        if(wampus == null) return List.of();

        Set<Pos> allowed = new HashSet<>(allNeighbors(wampus));
        allowed.add(wampus);
        allowed.add(start);
        allowed.add(target);

        if(!allowed.contains(start) || !allowed.contains(target)) return List.of();
        if(start.equals(target)) return List.of(start);

        ArrayDeque<Pos> queue = new ArrayDeque<>();
        Map<Pos, Pos> previous = new HashMap<>();
        queue.add(start);
        previous.put(start, null);

        while(!queue.isEmpty()){
            Pos current = queue.removeFirst();
            for(Pos next : allNeighbors(current)){
                if(!allowed.contains(next) || previous.containsKey(next)) continue;
                previous.put(next, current);
                if(next.equals(target)) return restorePath(previous, target);
                queue.addLast(next);
            }
        }
        return List.of();
    }

    private Pos nearestGoldCandidate(Pos from){
        Pos best = null;
        int bestDistance = Integer.MAX_VALUE;
        for(Pos p : goldSearchCandidates){
            if(visited.contains(p)) continue;
            if(pits.contains(p)) continue;
            List<Pos> path = shortestGoldSearchPath(from, p);
            if(path.size() > 1 && path.size() < bestDistance){
                best = p;
                bestDistance = path.size();
            }
        }
        return best;
    }

    private Pos nearestInformationCell(Pos from){
        Pos best = null;
        int bestDistance = Integer.MAX_VALUE;
        for(Pos p : visited){
            boolean useful = false;
            for(Pos n : allNeighbors(p)){
                if(!isProvablySafe(n) && !pits.contains(n)){
                    useful = true;
                    break;
                }
            }
            if(!useful) continue;

            List<Pos> path = shortestPath(from, p, true, true);
            if(path.size() > 1 && path.size() < bestDistance){
                best = p;
                bestDistance = path.size();
            }
        }
        return best;
    }

    private boolean isProvablySafe(Pos p){
        if(pits.contains(p)) return false;
        if(!notPits.contains(p)) return false;
        return wampusDead || !possibleWampus.contains(p);
    }

    private List<Pos> shortestPathToAdjacent(Pos start, Pos target){
        List<Pos> best = List.of();
        for(Pos adjacent : allNeighbors(target)){
            if(!isProvablySafe(adjacent)) continue;
            List<Pos> path = shortestPath(start, adjacent, true, true);
            if(path.isEmpty()) continue;
            if(best.isEmpty() || path.size() < best.size()) best = path;
        }
        return best;
    }

    private List<Pos> shortestPath(Pos start, Pos target, boolean safeOnly, boolean avoidWampus){
        if(start.equals(target)) return List.of(start);

        ArrayDeque<Pos> queue = new ArrayDeque<>();
        Map<Pos, Pos> previous = new HashMap<>();
        queue.add(start);
        previous.put(start, null);

        while(!queue.isEmpty()){
            Pos current = queue.removeFirst();
            for(Pos next : allNeighbors(current)){
                if(previous.containsKey(next)) continue;
                if(safeOnly && !isProvablySafe(next) && !next.equals(target)) continue;
                if(avoidWampus && !wampusDead && next.equals(wampus) && !next.equals(target)) continue;
                previous.put(next, current);
                if(next.equals(target)) return restorePath(previous, target);
                queue.addLast(next);
            }
        }
        return List.of();
    }

    private List<Pos> restorePath(Map<Pos, Pos> previous, Pos target){
        LinkedList<Pos> path = new LinkedList<>();
        Pos current = target;
        while(current != null){
            path.addFirst(current);
            current = previous.get(current);
        }
        return path;
    }

    private void moveOnShortestSafePath(Pos target, Environment env){
        List<Pos> path = shortestPath(pos(), target, true, true);
        if(path.size() > 1) moveTo(path.get(1), env);
    }

    private void moveTo(Pos next, Environment env){
        int dy = next.y - y;
        int dx = next.x - x;
        if(dy == -1) direction = 0;
        else if(dx == 1) direction = 1;
        else if(dy == 1) direction = 2;
        else if(dx == -1) direction = 3;

        y = next.y;
        x = next.x;
        observeCurrent(env);
        recomputeKnowledge();
    }

    private void shootWampus(Environment env, Pos target){
        if(target.manhattan(pos()) != 1 || !arrow || wampus == null || !target.equals(wampus)) return;

        int dy = target.y - y;
        int dx = target.x - x;
        if(dy == -1) direction = 0;
        else if(dx == 1) direction = 1;
        else if(dy == 1) direction = 2;
        else if(dx == -1) direction = 3;
        else return;

        arrow = false;
        env.removeObject(EnvObjectType.WAMPUS, target.y, target.x);
        wampusDead = true;
        possibleWampus.clear();
        mind.wampus = mind.getOrCreateNode(target.y, target.x);
        mind.wampus.setGuess(EnvObjectType.WAMPUS, GuessType.HAVENT);
    }

    private List<Pos> allNeighbors(Pos p){
        List<Pos> result = new ArrayList<>(4);
        if(p.y > 0) result.add(new Pos(p.y - 1, p.x));
        if(p.x + 1 < worldWidth) result.add(new Pos(p.y, p.x + 1));
        if(p.y + 1 < worldHeight) result.add(new Pos(p.y + 1, p.x));
        if(p.x > 0) result.add(new Pos(p.y, p.x - 1));
        return result;
    }

    private Pos pos(){ return new Pos(y, x); }

    int getY(){ return y; }
    int getX(){ return x; }
    public MindMap getMind(){ return mind; }
    boolean hasGold(){ return hasGold; }
    boolean isWampusDead(){ return wampusDead; }
    boolean isAtStart(){ return y == startY && x == startX; }
}
