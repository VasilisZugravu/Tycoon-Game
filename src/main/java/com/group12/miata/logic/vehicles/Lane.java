package com.group12.miata.logic.vehicles;

import com.group12.miata.engine.Direction;

//Helper record for bidirectional traffic; used in hashmap
public record Lane(int x, int y, Direction direction) { }
