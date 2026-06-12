# Miata

[![pipeline status](https://szofttech.inf.elte.hu/software-technology-2026/group-12/miata/badges/master/pipeline.svg)](https://szofttech.inf.elte.hu/software-technology-2026/group-12/miata/-/pipelines)


Miata is an exciting Transport Tycoon game inspired by OpenTTD. Buy vehicles, create routes and manage passenger and freight movement between the industries and the cities. The future prosperity of the area depends on you!

## Features
- Buy and sell cars, trucks and buses
- Place bus stops to unlock passenger routes — stops near cities accumulate waiting passengers based on the city's population
- Place freight stops near industries and cities to move freight around; longer hauls pay more
- Cities grow when you serve them well: transported passengers and delivered goods boost population, which in turn creates more demand
- Build garages to repair broken down vehicles and keep the routes running
- Demolish roads, stops, signals and garages with the bulldozer tool to redesign your network
- Yearly profit-and-loss statement, loans with interest, and bankruptcy if you run out of cash
- Create a lucrative transportation network and watch the money flowing in

## Further Reading
You can find more info about the design choices and the technical specs in the project's [wiki](https://szofttech.inf.elte.hu/software-technology-2026/group-12/miata/-/wikis/home).

## License
Miata is licensed under the GNU General Public License v2.0 (GPLv2). See [LICENSE](LICENSE).

This project includes OpenGFX sprite assets from the OpenTTD project, licensed under GPLv2.
OpenGFX source: https://github.com/OpenTTD/OpenGFX



## CI Pipeline

This project includes a GitLab CI pipeline in [.gitlab-ci.yml](.gitlab-ci.yml) that runs selected automated tests on each push and merge request.

Current CI test scope:

1. Stage `build` with job `build_app`
1. Job `test_engine`
2. Job `test_logic`

Each job publishes JUnit reports from `target/surefire-reports/*.xml` so test results are visible in GitLab.

### Build Stage (`build_app`)

The build stage runs before tests and answers one question: can the project be compiled and packaged successfully.

Build command:
1. `mvn $MAVEN_CLI_OPTS -DskipTests package`

What this checks:
1. Dependencies can be resolved.
2. Java sources compile without errors.
3. Maven can package the application into a JAR.

What this does not check:
1. It does not execute unit tests (`-DskipTests`).
2. It does not verify runtime game logic behavior.

Produced artifact:
1. `target/*.jar` (stored by CI as a build artifact).

## What We Implemented

1. Added JUnit 5 test dependencies and Surefire configuration in [pom.xml](pom.xml).
2. Added GitLab CI stages/jobs in [.gitlab-ci.yml](.gitlab-ci.yml): `build_app`, `test_engine`, and `test_logic`.
3. Added engine and map tests for traffic lights and map initialization/forest behavior.
4. Added logic tests for transport stops, vehicles, garage, city, economy, and industries.
5. Added pipeline status badge at the top of this README.

## Test Details

### `test_engine` job

### `TrafficLightTest`

1. `constructorSetsInitialState`
: Verifies `x`, `y`, phase duration, initial countdown, and initial phase (`NS_GREEN`).
2. `constructorRejectsNonPositivePhaseDuration`
: Verifies invalid phase durations (`0`, negative) throw `IllegalArgumentException`.
3. `tickSwitchesPhaseAfterDurationAndResetsCounter`
: Verifies phase switches after the configured tick count and countdown is reset.
4. `setPhaseDurationResetsCountdown`
: Verifies updating phase duration also resets the switch countdown.
5. `canProceedReflectsCurrentPhaseRules`
: Verifies movement permission logic for active phase (north/south vs east/west behavior).

### `TrafficLightManagerTest`

1. `purchaseAndPlaceTrafficLightSucceedsOnCrossroad`
: Verifies successful purchase on a valid crossroad, light placement, and balance deduction.
2. `purchaseAndPlaceTrafficLightFailsWhenBalanceIsTooLow`
: Verifies purchase fails with insufficient funds and balance remains unchanged.
3. `setPhaseDurationReturnsNotFoundWhenLightDoesNotExist`
: Verifies manager returns `ERROR_NOT_FOUND` when changing duration for a missing light.

### `GameMapForestGenerationTest`

1. `mapInitializationHasExpectedDimensionsAndCoreTileCounts`
: Verifies map loads with `50x50` size, exactly `27` city tiles, exactly `32` industry tiles, and at least one road tile.
2. `forestGenerationCreatesAtLeastOneForestTileWithinBounds`
: Verifies randomized generation creates at least one forest tile and all counted forest tiles are in map bounds.
3. `forestGenerationDoesNotOverwriteFixedCityAndIndustryTiles`
: Verifies known city/industry anchor tiles remain city/industry after forest generation.

### `test_logic` job

### `LogicTransportStopsTest`

1. `addAndRemoveBusAndFreightStops`
: Verifies bus and freight stops can be added at valid locations, are retrievable by coordinate/type, stop counts are updated correctly, duplicate placement is rejected, and removed stops become inactive.

### `LogicVehiclesTest`

1. `pathfinderFindsPathBetweenConnectedRoads`
: Verifies the pathfinder returns a non-empty route between connected road lanes and every returned lane is on a road tile.
2. `carAgingReducesSellPrice`
: Verifies a purchased car ages through ticks and then sells for less than initial price (wear/depreciation behavior).

### `LogicGarageTest`

1. `garageQueueAndChargesWorkAsExpected`
: Verifies garage accepts vehicles on accessible road entrance, queues additional vehicles, advances to next vehicle, and applies maintenance charges to the economy.

### `LogicCityTest`

1. `cityReceivesFreightAndIncreasesBalance`
: Verifies delivered freight increases economy balance according to city material price.
2. `cityRejectsInvalidFreightInput`
: Verifies invalid freight input (`null` type or non-positive amount) is rejected with no balance change.
3. `cityMaterialPriceAndNameAreExposed`
: Verifies city name and configured material prices are returned correctly.

### `LogicEconomyTest`

1. `addAndSpendBalanceBehaveCorrectly`
: Verifies adding money, successful spending, and failed spending when funds are insufficient.
2. `mandatoryChargeDeductsWhenAffordable`
: Verifies mandatory charges deduct balance when affordable.

### `LogicIndustriesTest`

1. `factoryConsumesInputsAndProducesOutputsOnTick`
: Verifies factory industries consume required inputs and produce outputs on tick when resources are sufficient.
2. `factoryDoesNotProduceWithoutRequiredInputs`
: Verifies production does not happen without required input materials.
3. `harvesterProducesAndRejectsIncomingMaterials`
: Verifies harvester industries reject incoming materials and produce harvest outputs on tick.

