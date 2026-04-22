package com.group12.miata.ui;

public interface GameUiController {
    int getMapWidth();
    int getMapHeight();

    UiTile getTileAt(int x, int y);

    UiBuildResult tryBuildRoad(int x, int y);

    int getFunds();
    int getPopulation();
    int getMonthlyIncome();
    String getDisplayDate();
    int getRoadBuildCost();
    void advanceSimulation();
    void addFunds(int amount);

    void setSpeed(UiSpeed speed);
    UiSpeed getCurrentSpeed();

    // ── HUD extras ──────────────────────────────────────────────────────────
    int getTickCount();
    String getSpeedLabel();

    // ── Traffic lights ───────────────────────────────────────────────────────
    int getTrafficLightCost();
    UiBuildResult placeTrafficLight(int x, int y, int phaseDuration);
    boolean isTrafficLightAt(int x, int y);
    int getTrafficLightPhaseDuration(int x, int y);
    boolean setTrafficLightPhaseDuration(int x, int y, int duration);

    // ── Forest road payment ──────────────────────────────────────────────────
    int getForestExtraCost();
    UiBuildResult respondToForestRoadPayment(boolean pay);

    // ── Stops (bus & freight) ────────────────────────────────────────────────
    int getBusStopCost();
    int getFreightStopCost();
    UiBuildResult placeBusStop(int x, int y);
    UiBuildResult placeFreightStop(int x, int y);
    boolean removeStop(int x, int y);
    boolean isBusStopAt(int x, int y);
    boolean isFreightStopAt(int x, int y);
    int getBusStopCount();
    int getFreightStopCount();
}
