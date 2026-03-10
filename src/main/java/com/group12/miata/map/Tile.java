package com.group12.miata.map;

public class Tile {
    private final int x;
    private final int y;
    private TileType type;
    private IndustryType industryType;

    public Tile(int x, int y) {
        this.x = x;
        this.y = y;
        this.type = TileType.EMPTY;
        this.industryType = IndustryType.NONE;
    }

    public TileType getType() { return type; }
    public void setType(TileType type) { this.type = type; }
    
    public IndustryType getIndustryType() { return industryType; }
    public void setIndustryType(IndustryType industryType) { this.industryType = industryType; }
    
    public int getX() { return x; }
    public int getY() { return y; }
}