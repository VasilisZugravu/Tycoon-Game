# Miata

[![pipeline status](https://szofttech.inf.elte.hu/software-technology-2026/group-12/miata/badges/master/pipeline.svg)](https://szofttech.inf.elte.hu/software-technology-2026/group-12/miata/-/pipelines)

## CI Pipeline (GitLab)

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



## Getting started

To make it easy for you to get started with GitLab, here's a list of recommended next steps.

Already a pro? Just edit this README.md and make it your own. Want to make it easy? [Use the template at the bottom](#editing-this-readme)!

## Add your files

* [Create](https://docs.gitlab.com/ee/user/project/repository/web_editor.html#create-a-file) or [upload](https://docs.gitlab.com/ee/user/project/repository/web_editor.html#upload-a-file) files
* [Add files using the command line](https://docs.gitlab.com/topics/git/add_files/#add-files-to-a-git-repository) or push an existing Git repository with the following command:

```
cd existing_repo
git remote add origin https://szofttech.inf.elte.hu/software-technology-2026/group-12/miata.git
git branch -M master
git push -uf origin master
```

## Integrate with your tools

* [Set up project integrations](https://szofttech.inf.elte.hu/software-technology-2026/group-12/miata/-/settings/integrations)

## Collaborate with your team

* [Invite team members and collaborators](https://docs.gitlab.com/ee/user/project/members/)
* [Create a new merge request](https://docs.gitlab.com/ee/user/project/merge_requests/creating_merge_requests.html)
* [Automatically close issues from merge requests](https://docs.gitlab.com/ee/user/project/issues/managing_issues.html#closing-issues-automatically)
* [Enable merge request approvals](https://docs.gitlab.com/ee/user/project/merge_requests/approvals/)
* [Set auto-merge](https://docs.gitlab.com/user/project/merge_requests/auto_merge/)

## Test and Deploy

Use the built-in continuous integration in GitLab.

* [Get started with GitLab CI/CD](https://docs.gitlab.com/ee/ci/quick_start/)
* [Analyze your code for known vulnerabilities with Static Application Security Testing (SAST)](https://docs.gitlab.com/ee/user/application_security/sast/)
* [Deploy to Kubernetes, Amazon EC2, or Amazon ECS using Auto Deploy](https://docs.gitlab.com/ee/topics/autodevops/requirements.html)
* [Use pull-based deployments for improved Kubernetes management](https://docs.gitlab.com/ee/user/clusters/agent/)
* [Set up protected environments](https://docs.gitlab.com/ee/ci/environments/protected_environments.html)

***

# Editing this README

When you're ready to make this README your own, just edit this file and use the handy template below (or feel free to structure it however you want - this is just a starting point!). Thanks to [makeareadme.com](https://www.makeareadme.com/) for this template.

## Suggestions for a good README

Every project is different, so consider which of these sections apply to yours. The sections used in the template are suggestions for most open source projects. Also keep in mind that while a README can be too long and detailed, too long is better than too short. If you think your README is too long, consider utilizing another form of documentation rather than cutting out information.

## Name
Choose a self-explaining name for your project.

## Description
Let people know what your project can do specifically. Provide context and add a link to any reference visitors might be unfamiliar with. A list of Features or a Background subsection can also be added here. If there are alternatives to your project, this is a good place to list differentiating factors.

## Badges
On some READMEs, you may see small images that convey metadata, such as whether or not all the tests are passing for the project. You can use Shields to add some to your README. Many services also have instructions for adding a badge.

## Visuals
Within a particular ecosystem, there may be a common way of installing things, such as using Yarn, NuGet, or Homebrew. However, consider the possibility that whoever is reading your README is a novice and would like more guidance. Listing specific steps helps remove ambiguity and gets people to using your project as quickly as possible. If it only runs in a specific context like a particular programming language version or operating system or has dependencies that have to be installed manually, also add a Requirements subsection.
## Usage
Use examples liberally, and show the expected output if you can. It's helpful to have inline the smallest example of usage that you can demonstrate, while providing links to more sophisticated examples if they are too long to reasonably include in the README.

## Support
Tell people where they can go to for help. It can be any combination of an issue tracker, a chat room, an email address, etc.

## Roadmap
If you have ideas for releases in the future, it is a good idea to list them in the README.

## Contributing
State if you are open to contributions and what your requirements are for accepting them.

For people who want to make changes to your project, it's helpful to have some documentation on how to get started. Perhaps there is a script that they should run or some environment variables that they need to set. Make these steps explicit. These instructions could also be useful to your future self.

You can also document commands to lint the code or run tests. These steps help to ensure high code quality and reduce the likelihood that the changes inadvertently break something. Having instructions for running tests is especially helpful if it requires external setup, such as starting a Selenium server for testing in a browser.

## Authors and acknowledgment
Show your appreciation to those who have contributed to the project.

## License
For open source projects, say how it is licensed.

## Project status
If you have run out of energy or time for your project, put a note at the top of the README saying that development has slowed down or stopped completely. Someone may choose to fork your project or volunteer to step in as a maintainer or owner, allowing your project to keep going. You can also make an explicit request for maintainers.
