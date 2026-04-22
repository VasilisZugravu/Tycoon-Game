# Vehicle System Testing Guide

## Quick Start

```bash
mvn clean compile
mvn exec:java -Dexec.mainClass=com.group12.miata.Main
```

## Feature Test Walkthrough

### 1️⃣ **Build Infrastructure** (2 min)
1. Click **🛤 Build Road** button
2. Click to build a 5×5 road network
3. Verify roads are connected

### 2️⃣ **Place Garage** (1 min)
1. Click **🏠 Garage** button
2. Click on a road tile with at least one adjacent road
3. ✅ Garage appears, dealership dialog opens
4. ✅ HUD shows: 🏠 1

### 3️⃣ **Buy Vehicle** (1 min)
1. In dealership, select **Miata** ($8,900)
2. Click **Buy**
3. ✅ Yellow car spawns on garage tile
4. ✅ HUD shows: 🚗 1
5. ✅ Car starts moving (wandering mode)

### 4️⃣ **Inspect Vehicle** (30 sec)
1. Click **🔍 Inspect** button
2. Click on moving vehicle
3. ✅ Right panel shows:
   - Vehicle ID
   - Type: CAR
   - Model: Miata
   - Capacity: 2
   - State: ENROUTE
   - Direction: NORTH/SOUTH/EAST/WEST
4. ✅ Two buttons visible:
   - 🗺️ Assign Route (blue)
   - ❌ Sell Vehicle (red)

### 5️⃣ **Place Stops** (1 min)
1. Click **🚌 Bus Stop** button
2. Click on 2-3 road tiles to place stops
3. ✅ Each stop costs $300
4. ✅ Bus stop icons appear

### 6️⃣ **Assign Route** (1 min) ⭐ **NEW FEATURE**
1. Click **🔍 Inspect** → click vehicle
2. Click **🗺️ Assign Route** button
3. ✅ Dialog: "Click stops to build route. Press ENTER to confirm or ESC to cancel."
4. Click 2-3 bus stops on the map
5. ✅ Status bar updates: "✅ Added stop at (X,Y)"
6. Press **ENTER** key
7. ✅ Dialog: "Route assigned successfully!"
8. ✅ Vehicle now follows assigned route
9. Watch vehicle visit each stop in order

### 7️⃣ **Test Earnings** (2 min) ⭐ **NEW FEATURE**
1. Watch assigned vehicle reach a stop
2. Check console output:
   ```
   [Vehicle #1] Reached stop, earned $20
   ```
3. ✅ HUD funds increase by $20 (car) / $50 (bus) / $100 (truck)
4. Vehicle continues to next stop
5. Earnings repeat at each stop visit

### 8️⃣ **Delete Vehicle** (30 sec)
1. Click vehicle → **❌ Sell Vehicle**
2. ✅ Confirmation dialog appears
3. Click OK
4. ✅ Vehicle disappears from map
5. ✅ HUD updates: 🚗 0

### 9️⃣ **Buy Different Types** (2 min)
1. Click garage → dealership reopens
2. Buy **Citaro** bus ($25,000)
   - ✅ Blue bus, larger than car
   - Earns $50 per stop
3. Buy **TGA** truck ($20,000)
   - ✅ Brown truck, medium size
   - Earns $100 per stop

### 🔟 **Advanced: Multi-Vehicle Routes** (3 min)
1. Assign different routes to 3 vehicles
2. Place 5+ stops in different patterns
3. Watch traffic flow with multiple vehicles
4. Check console for earnings from all vehicles
5. ✅ Each vehicle follows its own route independently

## 🐛 Troubleshooting

**Vehicle not moving?**
- Check console: "[FleetManager] spawned OK"
- Vehicle state should be ENROUTE (not IDLE)
- Ensure garage has adjacent road

**Can't assign route?**
- Click vehicle first, then "Assign Route"
- Must have stops placed on roads
- Press ENTER to confirm (not just ESC)

**No earnings?**
- Vehicle must reach stop (console: "Reached stop")
- Check vehicle type: CAR=$20, BUS=$50, TRUCK=$100
- Funds update in HUD immediately

**Keyboard not working?**
- Click on map panel to focus
- GameMapPanel must be active window
- Try clicking map once before pressing ENTER/ESC

## 📊 Performance Tests

**Stress Test:**
1. Build 20×20 road grid
2. Place 10 garages
3. Buy 30 vehicles (10 per type)
4. Assign routes to all
5. Speed: Press `fast` in terminal
6. ✅ Should maintain 10 FPS+ with smooth movement

## ✅ Success Criteria

All features pass when:
- [ ] Vehicles render as colored shapes (not dots)
- [ ] HUD shows live vehicle/garage counts
- [ ] Click vehicle → info panel appears
- [ ] Assign route → vehicle follows stops
- [ ] Vehicle earns money → funds increase
- [ ] Delete vehicle → removed from map
- [ ] Multiple vehicles coexist smoothly
- [ ] Console shows earning logs

---

**Test Duration**: ~15 minutes for full walkthrough  
**Last Updated**: 2026-04-23 01:50 UTC
