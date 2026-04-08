package com.group12.miata.logic.vehicles;

import com.group12.miata.map.GameMap;

import java.util.PriorityQueue;
import java.util.Queue;

public class Pathfinder {

    private final GameMap gameMap;

    public Pathfinder(GameMap gameMap) {
        this.gameMap = gameMap;
    }

    /*
    public Queue<Lane> pathFinder(Lane start, Lane end) {

    }*/

    private int manhattanDistance(Lane a, Lane b) {
        return Math.abs(a.x() - b.x()) + Math.abs(a.y() - b.y());
    }

    private record AStarNode(Lane lane, AStarNode parent, int g, int h) implements Comparable<AStarNode> {

        public int f() {
            return this.g + this.h;
        }

        @Override
        public int compareTo(AStarNode other) {
            int compare = Integer.compare(this.f(), other.f());

            if (compare == 0) { // Tie breaking as best practice
                compare = Integer.compare(this.h, other.h); // Prefer the node closest to end
            }
            return compare;
        }
    }

}

