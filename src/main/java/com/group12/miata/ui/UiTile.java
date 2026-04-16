package com.group12.miata.ui;

public class UiTile {
    private final int x;
    private final int y;
    private final UiTileType type;
    private final String title;
    private final String description;

    public UiTile(int x, int y, UiTileType type, String title, String description) {
        this.x = x;
        this.y = y;
        this.type = type;
        this.title = title;
        this.description = description;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public UiTileType getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }
}