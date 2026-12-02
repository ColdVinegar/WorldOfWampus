package com.example.worldofwampus;

import java.util.*;

/**
 * Агент для World of Wampus.
 *
 * Важное правило: Hero никогда не читает содержимое непосещённых клеток.
 * env.getObject() используется только для текущей клетки после входа в неё —
 * это имитация датчиков агента.
 */
public class Hero {
    private int y;
    private int x;
    private final int startY;
    private final int startX;
    private final MindMap mind;

    /** true, если стрела ещё не использована. */
    boolean arrow = true;

    /** true после того, как герой реально наступил на золото. */
    private boolean hasGold = false;

    /** Направление взгляда: 0=вверх, 1=вправо, 2=вниз, 3=влево. */
    private int direction = 1;

    /** Клетки, на которых герой уже побывал и снял показания датчиков. */
    private final Set<Pos> visited = new HashSet<>();

    /** Наблюдения только за реально посещёнными клетками. */
    private final Map<Pos, Observation> observations = new HashMap<>();

    /** Известные безопасные клетки. */
    private final Set<Pos> safe = new HashSet<>();

    /** Точно установленные ямы. */
    private final Set<Pos> pits = new HashSet<>();

    /** Клетки, которые точно НЕ являются ямами. */
    private final Set<Pos> notPits = new HashSet<>();

    /** Точно установленный Вампус. */
    private Pos wampus = null;
    /** Все клетки, в которых по текущим наблюдениям ещё может находиться Вампус. */
    private final Set<Pos> possibleWampus = new HashSet<>();

    /** Точно найденное золото. В данной модели оно определяется только при входе. */
    private Pos gold = null;

    /** true после убийства Вампуса. */
    private boolean wampusDead = false;

    private enum Sense { STENCH, BREEZE, GLITTER, BUMP, SCREAM }

    private record Pos(int y, int x) {
        int manhattan(Pos other) {
            return Math.abs(y - other.y) + Math.abs(x - other.x);
        }
    }

    private record Observation(boolean stench, boolean breeze, boolean glitter,
                               boolean bump, boolean scream) {}

    Hero(int y, int x) {
        this.y = y;
        this.x = x;
        this.startY = y;
        this.startX = x;
        this.mind = new MindMap();
        Pos start = new Pos(y, x);
        safe.add(start);
        notPits.add(start);
        mind.addNode(new MindMapNode(y, x));
    }

    /**
     * Один такт агента.
     *
     * Приоритеты:
     * 1. На текущей клетке забрать золото, если оно обнаружено.
     * 2. Если золото уже есть — кратчайшим безопасным путём вернуться домой.
     * 3. Если Вампус точно определён и ещё жив — убить его одной стрелой.
     * 4. Иначе перейти на кратчайшую неизученную клетку, которая доказанно безопасна.
     * 5. Если безопасная граница отсутствует — выполнить дополнительный безопасный
     *    обход уже изученной области, пока новое измерение не даст информацию.
     */
    void step(Environment env) {
        Pos current = pos();
        observeCurrent(env);

        // Победа по смыслу задания наступает после возврата на исходную клетку с золотом.
        if (hasGold && current.y == startY && current.x == startX) {
            return;
        }

        // Золото определяется только непосредственно на клетке с золотом.
        if (!hasGold && current.y == startY && current.x == startX && gold != null) {
            hasGold = true;
        }

        if (hasGold) {
            moveAlongShortestSafePath(env, new Pos(startY, startX));
            return;
        }

        // Сначала максимально используем уже накопленные наблюдения.
        recomputeKnowledge(env);

        // Если Wumpus определён точно — стреляем только в соседнюю клетку.
        if (!wampusDead && arrow && wampus != null && current.manhattan(wampus) == 1) {
            shootWampus(env, wampus);
            recomputeKnowledge(env);
            return;
        }

        // Если Вампус известен, но далеко — строим безопасный кратчайший путь к нему.
        // Стрелять будем только после достижения соседней клетки.
        if (!wampusDead && arrow && wampus != null) {
            List<Pos> path = shortestPathToAdjacent(current, wampus);
            if (path.size() > 1) {
                moveTo(path.get(1), env);
                return;
            }
        }

        // Ищем ближайшую неисследованную безопасную клетку.
        Pos frontier = nearestFrontier(current, env);
        if (frontier != null) {
            List<Pos> path = shortestPath(current, frontier, true, true);
            if (path.size() > 1) {
                moveTo(path.get(1), env);
                return;
            }
        }

        // Все доступные безопасные клетки уже исследованы. Обходим безопасную область
        // кратчайшим путём до клетки, где ещё можно получить новую информацию.
        Pos information = nearestInformationCell(current, env);
        if (information != null) {
            List<Pos> path = shortestPath(current, information, true, true);
            if (path.size() > 1) {
                moveTo(path.get(1), env);
                return;
            }
        }
    }

    /** Считывание датчиков только текущей клетки. */
    private void observeCurrent(Environment env) {
        this.worldHeight = env.getHeight();
        this.worldWidth = env.getWidth();
        Pos p = pos();
        if (visited.contains(p)) return;

        EnumMap<EnvObjectType, EnvObject> cell = env.getObject(y, x);
        Observation o = new Observation(
                cell.containsKey(EnvObjectType.STENCH),
                cell.containsKey(EnvObjectType.SMELL),
                cell.containsKey(EnvObjectType.GLITTER),
                false,
                false
        );
        observations.put(p, o);
        visited.add(p);
        safe.add(p);
        notPits.add(p);

        MindMapNode n = node(p);
        n.setGuess(EnvObjectType.PIT, GuessType.HAVENT);
        n.setGuess(EnvObjectType.WAMPUS, GuessType.HAVENT);
        n.setGuess(EnvObjectType.GOLD, o.glitter ? GuessType.HAVE : GuessType.HAVENT);
        if (o.glitter) {
            hasGold = true;
            gold = p;
            mind.gold = n;
            // Блеск означает, что герой физически находится на золоте.
            // Сразу забираем его: в мире больше не должно оставаться GOLD/GLITTER.
            env.removeObject(EnvObjectType.GOLD, p.y, p.x);
            env.removeObject(EnvObjectType.GLITTER, p.y, p.x);
        }
        if (o.scream) wampusDead = true;
    }

    /** Решение ограничений на ямы. */
    private void solvePitConstraints(Environment env) {
        Set<Pos> definitelyPit = new HashSet<>(pits);
        Set<Pos> definitelyNotPit = new HashSet<>(notPits);

        // Отсутствие ветерка означает: ни один сосед не является ямой.
        for (Map.Entry<Pos, Observation> e : observations.entrySet()) {
            if (!e.getValue().breeze) {
                for (Pos n : neighbors(e.getKey(), env)) definitelyNotPit.add(n);
            }
        }

        // Если уже известная яма объясняет ветерок, ограничение выполнено.
        // Иначе формируем дизъюнктивную клаузу: хотя бы один сосед — яма.
        List<List<Pos>> clauses = new ArrayList<>();
        Set<Pos> variables = new HashSet<>();
        for (Map.Entry<Pos, Observation> e : observations.entrySet()) {
            if (!e.getValue().breeze) continue;
            List<Pos> clause = new ArrayList<>();
            boolean satisfied = false;
            for (Pos n : neighbors(e.getKey(), env)) {
                if (definitelyPit.contains(n)) {
                    satisfied = true;
                    break;
                }
                if (!definitelyNotPit.contains(n)) {
                    clause.add(n);
                    variables.add(n);
                }
            }
            if (!satisfied && !clause.isEmpty()) clauses.add(clause);
        }

        // Тестируем каждую переменную в обоих состояниях. Если одно из состояний
        // несовместимо со всей системой ограничений, состояние доказано точно.
        for (Pos v : variables) {
            boolean canBePit = pitModelSatisfiable(variables, clauses, v, true, env);
            boolean canBeSafe = pitModelSatisfiable(variables, clauses, v, false, env);
            if (canBePit && !canBeSafe) definitelyPit.add(v);
            if (!canBePit && canBeSafe) definitelyNotPit.add(v);
        }

        pits.clear();
        pits.addAll(definitelyPit);
        notPits.clear();
        notPits.addAll(definitelyNotPit);
        safe.addAll(notPits);
    }

    /**
     * Проверка выполнимости небольшой CSP для ям.
     * clauses — условия "хотя бы одна из этих клеток является ямой".
     */
    private boolean pitModelSatisfiable(Set<Pos> variables, List<List<Pos>> clauses,
                                        Pos forced, boolean forcedValue, Environment env) {
        Map<Pos, Boolean> assignment = new HashMap<>();
        assignment.put(forced, forcedValue);
        return pitDfs(new ArrayList<>(variables), clauses, assignment, env);
    }

    private boolean pitDfs(List<Pos> variables, List<List<Pos>> clauses,
                           Map<Pos, Boolean> assignment, Environment env) {
        // Полная проверка клауз после частичного присваивания.
        boolean allSatisfied = true;
        for (List<Pos> clause : clauses) {
            boolean satisfied = false;
            boolean unresolved = false;
            for (Pos p : clause) {
                Boolean value = assignment.get(p);
                if (value == null) unresolved = true;
                else if (value) {
                    satisfied = true;
                    break;
                }
            }
            if (!satisfied && !unresolved) return false;
            if (!satisfied) allSatisfied = false;
        }
        if (allSatisfied) return true;

        // Из-за правила генерации: соседние по стороне ямы невозможны.
        for (Map.Entry<Pos, Boolean> a : assignment.entrySet()) {
            if (!Boolean.TRUE.equals(a.getValue())) continue;
            for (Pos n : allNeighbors(a.getKey())) {
                Boolean value = assignment.get(n);
                if (Boolean.TRUE.equals(value)) return false;
            }
        }

        Pos next = null;
        for (Pos p : variables) {
            if (!assignment.containsKey(p)) {
                next = p;
                break;
            }
        }
        if (next == null) return false;

        // Сначала пробуем яму — это помогает быстрее закрывать положительные
        // ограничения ветерка.
        assignment.put(next, true);
        if (pitDfs(variables, clauses, assignment, env)) return true;
        assignment.put(next, false);
        if (pitDfs(variables, clauses, assignment, env)) return true;
        assignment.remove(next);
        return false;
    }

    /**
     * Полное логическое обновление знаний.
     *
     * Для ям используется система ограничений вида:
     *   breeze(cell) <=> хотя бы одна соседняя клетка содержит яму.
     *
     * Для Вампуса:
     *   stench(cell) <=> Вампус находится в одной из соседних клеток,
     *   причём Вампус ровно один.
     *
     * Золото здесь намеренно не выводится по соседним клеткам: по условию
     * блеск появляется только в самой клетке золота.
     */
    private void recomputeKnowledge(Environment env) {
        // 1. Ямы. Решаем систему логических ограничений, полученных
        // исключительно из ранее измеренных ветерков. Дополнительно учитывается
        // правило генератора этой программы: две ямы не могут иметь общую сторону.
        solvePitConstraints(env);

        // 2. Вампус — точная модель ограничений по Stench.
        Set<Pos> candidates = null;
        for (Map.Entry<Pos, Observation> e : observations.entrySet()) {
            Pos p = e.getKey();
            Observation o = e.getValue();
            Set<Pos> local = new HashSet<>(neighbors(p, env));
            if (o.stench) {
                if (candidates == null) candidates = local;
                else candidates.retainAll(local);
            } else {
                if (candidates != null) candidates.removeAll(local);
            }
        }

        possibleWampus.clear();
        if (!wampusDead && candidates != null) {
            candidates.removeAll(pits);
            // По правилам генерации яма не может иметь общей стороны с Вампусом.
            candidates.removeIf(c -> {
                for (Pos n : neighbors(c, env)) if (pits.contains(n)) return true;
                return false;
            });
            // Клетка самого Вампуса не обязана иметь запах: запах возникает
            // только у соседей. Поэтому посещённая клетка всё ещё может быть
            // местоположением Вампуса; если она была посещена безопасно, она
            // исключается следующим логическим условием через факт выживания.
            candidates.removeIf(visited::contains);
            possibleWampus.addAll(candidates);
        }

        if (!wampusDead) {
            // Вампус и яма не могут занимать одну клетку.
            notPits.addAll(possibleWampus);
            pits.removeAll(possibleWampus);
            if (possibleWampus.size() == 1) {
                wampus = possibleWampus.iterator().next();
                mind.wampus = node(wampus);
                mind.wampus.setGuess(EnvObjectType.WAMPUS, GuessType.HAVE);
                mind.wampus.setGuess(EnvObjectType.PIT, GuessType.HAVENT);
            } else {
                wampus = null;
            }
        } else if (wampus != null) {
            // В данной реализации генератора ямы не могут соседствовать с Wumpus.
            // После убийства Wumpus его соседние клетки безопасны для движения;
            // в одной из них находится золото по условию задачи.
            for (Pos n : neighbors(wampus, env)) {
                notPits.add(n);
                safe.add(n);
            }
        }

        // 3. Обновляем визуальное представление MindMap без изменения GUI.
        rebuildMindMap(env);
    }

    /**
     * Строит представление всех уже известных клеток. GUI продолжает использовать
     * тот же MindMap, но теперь он является отображением корректной базы знаний.
     */
    private void rebuildMindMap(Environment env) {
        for (Pos p : visited) {
            MindMapNode n = node(p);
            n.setGuess(EnvObjectType.PIT, GuessType.HAVENT);
            n.setGuess(EnvObjectType.WAMPUS, GuessType.HAVENT);
            n.setGuess(EnvObjectType.GOLD, GuessType.HAVENT);
        }

        for (Pos p : notPits) {
            node(p).setGuess(EnvObjectType.PIT, GuessType.HAVENT);
        }
        for (Pos p : pits) {
            node(p).setGuess(EnvObjectType.PIT, GuessType.HAVE);
        }
        if (wampus != null && !wampusDead) {
            node(wampus).setGuess(EnvObjectType.WAMPUS, GuessType.HAVE);
        }
        if (gold != null) {
            node(gold).setGuess(EnvObjectType.GOLD, GuessType.HAVE);
        }

        // Для GUI показываем MAYBE только там, где действительно существует
        // несколько допустимых вариантов.
        for (Pos p : frontierCandidates(env)) {
            if (pits.contains(p) || notPits.contains(p)) continue;
            MindMapNode n = node(p);
            n.setGuess(EnvObjectType.PIT, GuessType.MAYBE);
        }

        for (Pos p : stenchCandidates(env)) {
            if (p.equals(wampus) || visited.contains(p)) continue;
            MindMapNode n = node(p);
            n.setGuess(EnvObjectType.WAMPUS, GuessType.MAYBE);
        }

        // Связываем посещённые соседние клетки для существующей визуализации.
        for (Pos p : visited) {
            for (Pos n : neighbors(p, env)) {
                if (visited.contains(n) || frontierCandidates(env).contains(n)) {
                    mind.addLink(node(p), node(n));
                }
            }
        }
    }

    private Set<Pos> frontierCandidates(Environment env) {
        Set<Pos> result = new HashSet<>();
        for (Pos p : visited) {
            for (Pos n : neighbors(p, env)) {
                if (!visited.contains(n)) result.add(n);
            }
        }
        return result;
    }

    private Set<Pos> stenchCandidates(Environment env) {
        Set<Pos> result = new HashSet<>();
        for (Map.Entry<Pos, Observation> e : observations.entrySet()) {
            if (e.getValue().stench) result.addAll(neighbors(e.getKey(), env));
            else result.removeAll(neighbors(e.getKey(), env));
        }
        result.removeAll(pits);
        result.removeAll(visited);
        return result;
    }

    private Pos nearestFrontier(Pos from, Environment env) {
        Pos best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (Pos p : frontierCandidates(env)) {
            if (!isProvablySafe(p)) continue;
            int d = shortestPath(from, p, true, true).size();
            if (d > 0 && d < bestDistance) {
                best = p;
                bestDistance = d;
            }
        }
        return best;
    }

    private Pos nearestInformationCell(Pos from, Environment env) {
        Pos best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (Pos p : visited) {
            if (!hasUnresolvedNeighbor(p, env)) continue;
            List<Pos> path = shortestPath(from, p, true, true);
            if (path.size() > 1 && path.size() < bestDistance) {
                best = p;
                bestDistance = path.size();
            }
        }
        return best;
    }

    private boolean hasUnresolvedNeighbor(Pos p, Environment env) {
        for (Pos n : neighbors(p, env)) {
            if (!isProvablySafe(n) && !pits.contains(n)) return true;
        }
        return false;
    }

    private boolean isProvablySafe(Pos p) {
        return notPits.contains(p) && !pits.contains(p) && (wampusDead || (!p.equals(wampus) && !possibleWampus.contains(p)));
    }

    /** Кратчайший безопасный путь к клетке, соседней с Вампусом. */
    private List<Pos> shortestPathToAdjacent(Pos start, Pos w) {
        List<Pos> best = List.of();
        for (Pos target : allNeighbors(w)) {
            if (!isProvablySafe(target)) continue;
            List<Pos> path = shortestPath(start, target, true, true);
            if (path.isEmpty()) continue;
            if (best.isEmpty() || path.size() < best.size()) best = path;
        }
        return best;
    }

    /** Кратчайший путь по клеткам, доказанно безопасным для прохода. */
    private List<Pos> shortestPath(Pos start, Pos target, boolean safeOnly, boolean avoidWampus) {
        if (start.equals(target)) return List.of(start);

        ArrayDeque<Pos> queue = new ArrayDeque<>();
        Map<Pos, Pos> prev = new HashMap<>();
        queue.add(start);
        prev.put(start, null);

        while (!queue.isEmpty()) {
            Pos cur = queue.removeFirst();
            for (Pos n : allNeighbors(cur)) {
                if (prev.containsKey(n)) continue;
                if (safeOnly && !isProvablySafe(n) && !n.equals(target)) continue;
                if (avoidWampus && !wampusDead && n.equals(wampus) && !n.equals(target)) continue;
                prev.put(n, cur);
                if (n.equals(target)) return restorePath(prev, target);
                queue.addLast(n);
            }
        }
        return List.of();
    }

    private List<Pos> restorePath(Map<Pos, Pos> prev, Pos target) {
        LinkedList<Pos> path = new LinkedList<>();
        Pos p = target;
        while (p != null) {
            path.addFirst(p);
            p = prev.get(p);
        }
        return path;
    }

    private void moveAlongShortestSafePath(Environment env, Pos target) {
        Pos current = pos();
        List<Pos> path = shortestPath(current, target, true, true);
        if (path.size() > 1) moveTo(path.get(1), env);
    }

    private void moveTo(Pos next, Environment env) {
        int dy = next.y - y;
        int dx = next.x - x;
        if (dy == -1) direction = 0;
        else if (dx == 1) direction = 1;
        else if (dy == 1) direction = 2;
        else if (dx == -1) direction = 3;

        y = next.y;
        x = next.x;
        observeCurrent(env);
    }

    /** Стрельба в точно известного соседнего Вампуса. */
    private void shootWampus(Environment env, Pos target) {
        int dy = target.y - y;
        int dx = target.x - x;
        if (dy == -1) direction = 0;
        else if (dx == 1) direction = 1;
        else if (dy == 1) direction = 2;
        else if (dx == -1) direction = 3;
        else return;

        // По условию стрела летит вперёд. Мы стреляем только после того,
        // как цель доказанно определена и находится ровно на соседней клетке.
        arrow = false;
        env.removeObject(EnvObjectType.WAMPUS, target.y, target.x);
        wampusDead = true;
        mind.wampus = node(target);
        mind.wampus.setGuess(EnvObjectType.WAMPUS, GuessType.HAVENT);
    }

    private void markGold(Pos p) {
        MindMapNode n = node(p);
        n.setGuess(EnvObjectType.GOLD, GuessType.HAVE);
        mind.gold = n;
    }

    private MindMapNode node(Pos p) {
        MindMapNode n = mind.getNode(p.y, p.x);
        if (n == null) {
            n = new MindMapNode(p.y, p.x);
            mind.addNode(n);
        }
        return n;
    }

    private List<Pos> neighbors(Pos p, Environment env) {
        List<Pos> result = new ArrayList<>();
        for (int[] a : env.getAvail(p.y, p.x)) result.add(new Pos(a[0], a[1]));
        return result;
    }

    private List<Pos> allNeighbors(Pos p) {
        // Используем известные границы MindMap/Environment через сохранённые узлы.
        // Для BFS безопасной области достаточно локальных связей, построенных из env.
        // Этот метод переопределяется ниже в path search через known bounds.
        List<Pos> result = new ArrayList<>(4);
        if (p.y > 0) result.add(new Pos(p.y - 1, p.x));
        if (p.x + 1 < maxWidth()) result.add(new Pos(p.y, p.x + 1));
        if (p.y + 1 < maxHeight()) result.add(new Pos(p.y + 1, p.x));
        if (p.x > 0) result.add(new Pos(p.y, p.x - 1));
        return result;
    }

    // Границы восстанавливаются из известных узлов; actual Environment bounds are
    // stored when a sensor reading is taken.
    private int worldHeight = 1;
    private int worldWidth = 1;

    private int maxHeight() { return worldHeight; }
    private int maxWidth() { return worldWidth; }

    private Pos pos() { return new Pos(y, x); }

    int getY() { return y; }
    int getX() { return x; }
    public MindMap getMind() { return mind; }
}
