package com.group12.miata.map;

import com.group12.miata.logic.city.City;
import com.group12.miata.logic.industries.Industry;

public class Tile {
    private final int x;
    private final int y;
    private TileType type;
    private IndustryType industryType;
    private City city;
    private Industry industry;
    private boolean cityDriveable;

    public Tile(int x, int y) {
        this.x = x;
        this.y = y;
        this.type = TileType.EMPTY;
        this.industryType = IndustryType.NONE;
        this.city = null;
        this.industry = null;
        this.cityDriveable = false;
    }

    public TileType getType() { return type; }
    public void setType(TileType type) { this.type = type; }
    
    public IndustryType getIndustryType() { return industryType; }
    public void setIndustryType(IndustryType industryType) { this.industryType = industryType; }
    
    public int getX() { return x; }
    public int getY() { return y; }

    public City getCity() { return city; }
    public void setCity(City city) { this.city = city; }

    public Industry getIndustry() { return industry; }
    public void setIndustry(Industry industry) { this.industry = industry; }

    public boolean isCityDriveable() { return cityDriveable; }
    public void setCityDriveable(boolean cityDriveable) { this.cityDriveable = cityDriveable; }
}