package com.group12.miata.ui;

import java.util.List;
import java.util.Map;

import com.group12.miata.logic.vehicles.Lane;
import com.group12.miata.logic.vehicles.Vehicle;
import com.group12.miata.logic.vehicles.VehicleSpecs;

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

    // ── Garages ──────────────────────────────────────────────────────────────
    int getGarageCost();
    UiBuildResult placeGarage(int x, int y);
    boolean isGarageAt(int x, int y);

    // ── Fleet / Dealership ───────────────────────────────────────────────────
    /** All available vehicle models with name, type and price. */
    List<VehicleSpecs> getAvailableModels();
    /**
     * Buy the named model and spawn it at the given garage.
     * Deducts cost from economy. Returns ERROR_INSUFFICIENT_FUNDS or ERROR_UNKNOWN on failure.
     */
    UiBuildResult buyAndSpawnVehicle(String modelName, int garageX, int garageY);
    /** Returns current vehicle positions for rendering — map of Lane → Vehicle. */
    Map<Lane, Vehicle> getActiveVehicles();
    
    /** Find the vehicle at the given tile position (any direction). Returns null if none. */
    Vehicle getVehicleAt(int x, int y);
    /** Get all vehicles owned by the garage at (x,y). Returns empty list if no garage. */
    List<Vehicle> getGarageVehicles(int x, int y);
    /** Remove/sell a vehicle. Returns true if successful. */
    boolean removeVehicle(Vehicle vehicle);
    /** Get total vehicle count across all garages. */
    int getVehicleCount();
    /** Get total garage count. */
    int getGarageCount();
    
    // ── Route assignment ─────────────────────────────────────────────────────
    /** Enter route assignment mode for a specific vehicle. */
    void enterAssignRouteMode(Vehicle vehicle);
    /** Get the vehicle currently being assigned a route, or null. */
    Vehicle getRouteAssignmentVehicle();
    /** Add a stop to the current route being built. */
    void addStopToRoute(int x, int y);
    /** Confirm and apply the route to the vehicle. */
    void confirmRoute();
    /** Cancel route assignment mode. */
    void cancelRouteAssignment();
}
