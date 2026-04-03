package com.group12.miata.logic.vehicles;

import java.util.Objects;

//Helper class for bidirectional traffic; instances used in hashmap
public class Lane {
    public final int x;
    public final int y;
    public final Direction direction;

    public Lane(int x, int y, Direction direction) {
        this.x = x;
        this.y = y;
        this.direction = direction;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        Lane lane = (Lane) o;
        return x == lane.x && y == lane.y && direction == lane.direction;
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, y, direction);
    }

}
