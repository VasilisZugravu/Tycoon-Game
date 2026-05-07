package com.group12.miata.logic.vehicles;

import com.group12.miata.map.GameMap;
import com.group12.miata.engine.Direction;

import java.util.*;

public class Pathfinder {

    private final GameMap gameMap;

    public Pathfinder(GameMap gameMap) {
        this.gameMap = gameMap;
    }

    public Queue<Lane> findPath(Lane start, Lane end) {
        PriorityQueue<AStarNode> openSet = new PriorityQueue<>();
        HashSet<Lane> closedSet = new HashSet<>();

        AStarNode startNode = new AStarNode(start, null, 0, manhattanDistance(start, end));
        openSet.add(startNode);

        while (!openSet.isEmpty()) {
            AStarNode currentNode = openSet.poll();

            if (closedSet.contains(currentNode.lane)) {
                continue; // We already found a faster path with this lane
            }

            if (currentNode.lane.x() == end.x() && currentNode.lane.y() == end.y()) {
                return reconstructPath(startNode, currentNode);
            }

            closedSet.add(currentNode.lane);

            for (Lane neighbor : getNeighbors(currentNode.lane)) {
                if (closedSet.contains(neighbor)) {
                    continue; // Ignore the neighbor which is already evaluated.
                }

                int newCost = currentNode.g + 1; // Uniform cost
                AStarNode neighborNode = new AStarNode(neighbor, currentNode, newCost, manhattanDistance(neighbor, end));

                openSet.add(neighborNode);
            }
        }
        return new LinkedList<>(); // No path found
    }

    private int manhattanDistance(Lane a, Lane b) {
        return Math.abs(a.x() - b.x()) + Math.abs(a.y() - b.y());
    }

    private Queue<Lane> reconstructPath(AStarNode startNode, AStarNode endNode) {
        LinkedList<Lane> path = new LinkedList<>();
        AStarNode currentNode = endNode;

        while (currentNode != startNode) {
            path.addFirst(currentNode.lane);
            currentNode = currentNode.parent;
        }
        return path;
    }

    private List<Lane> getNeighbors(Lane lane) {
        List<Lane> neighbors = new ArrayList<>();
        int x = lane.x();
        int y = lane.y();

        if (gameMap.isDriveable(x + 1, y)) {
            neighbors.add(new Lane(x + 1, y, Direction.EAST));
        }
        if (gameMap.isDriveable(x - 1, y)) {
            neighbors.add(new Lane(x - 1, y, Direction.WEST));
        }
        if (gameMap.isDriveable(x, y + 1)) {
            neighbors.add(new Lane(x, y + 1, Direction.SOUTH));
        }
        if (gameMap.isDriveable(x, y - 1)) {
            neighbors.add(new Lane(x, y - 1, Direction.NORTH));
        }

        return neighbors;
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

