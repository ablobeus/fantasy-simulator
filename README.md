#  Grid War Simulation (Swords & Magic)

A Java simulation of a grid-based war between the **Kingdom** and the **Horde**.

**Problem (Phase 1):** the Kingdom starts larger but still loses too many soldiers. The output shows three sources:

1. **Healing order:** the healer tent treats patients first-come-first-served, so critical patients bleed out while they wait.
2. **Mana use:** casters cast greedily. Meteors hit their own soldiers, and casters run dry and never refill.
3. **Movement:** units walk straight through floods and earthquake cracks.

**Solution (Phase 2):** swap in three better policies (triage healing, mana rationing, terrain-aware movement). Army sizes, the map and the random numbers stay the same, and the program reports the improvement %.

## How to run

You need Java 21 or newer. Maven is needed only for the GUI.

### Console (required part)

```
javac -d out $(find src/main/java -name "*.java" -not -path "*/gui/*")
java -cp out war.sim.Main                          # menu
java -cp out war.sim.Main phase1 RIVER_VALLEY 87   # Phase 1 battle, scenario, seed
java -cp out war.sim.Main phase2 RIVER_VALLEY 87   # Phase 2 battle + improvement table
java -cp out war.sim.Main factors 1                # all scenarios, factor ranking
java -cp out war.sim.Main files 1                  # the 10 Phase 2 output files
```

In NetBeans or IntelliJ, open the folder as a Maven project and run `war.sim.Main`.
All results are saved in `output/`.

### GUI (bonus)

Windows: double-click `RUN-GUI-WINDOWS.bat` (downloads JavaFX on the first run, about 10 MB).
Mac/Linux: run `RUN-GUI-MAC-LINUX.command`. With Maven: `mvn javafx:run`. From an IDE: run `war.gui.Launcher`.

1. **Start screen:** choose the battlefield, the phase and the seed.
2. **Poses:** every unit has six poses (idle, two walking poses, attack/cast, hurt, dead) and walks with alternating legs.
3. **Combat effects:** arrows and fireballs fly, meteors fall and explode, swords slash, damage numbers float up and souls rise from the fallen.
4. **Disasters:**
   - Earthquakes shake the screen and open a deep crater.
   - Floods send foam waves across choppy, splashing water.
   - Mana storms pulse purple with lightning.
   - A UFO (alien invasion) zaps units with lasers and abducts them with a tractor beam.
5. **Demo battle:** River Valley, seed 87.
   - Phase 1: the Kingdom is destroyed (15 die waiting for a healer, 924 HP lost to floods).
   - Phase 2: the Kingdom wins with 26.5% losses.

> The GUI has been compiled and run with JavaFX 21.0.5, and a test program clicked through it: start screen, STEP, every forced event, the policy switches, a full battle to the result screen, replay and menu. Nothing threw an exception.

## Main loop (in `Main.java`)

Each loop iteration is one battle minute, and each line is one method call:

1. Roll events.
2. Update events.
3. Apply environment damage.
4. Armies act.
5. Admit the wounded.
6. Heal.
7. Waiting patients bleed.
8. Regenerate mana.
9. Remove the dead.
10. Record the step.
11. Print.
12. Pause for commander options (every 50 minutes).
13. Check end conditions.
14. Advance the clock.

## Where each rubric item is

1. **Abstract classes:** `Unit`, `MagicUnit`, `CombatCaster`, `Spell`, `WorldEvent`, `GridPathMovement`, and `Scenario` (abstract method per enum constant).
2. **Interfaces:** `Attacker`, `SpellCaster`, `Drawable`, `Copyable<T>`, `HealingPolicy`, `ManaPolicy`, `MovementPolicy`.
3. **Polymorphism:**
   - `attacker.fight()` works for warriors, archers and casters.
   - `spell.cast()` works for every spell.
   - `event.trigger()` works for every event.
   - Phase 1 vs Phase 2 is only a different `PolicySet`. There's no `if (phase == 2)` anywhere.
4. **Data structures:**
   - `Cell[][]` for the grid.
   - `ArrayDeque` for the FIFO queue and `PriorityQueue` for the triage queue.
   - `EnumMap` and `HashMap` (sprite cache).
   - Dijkstra path search in `GridPathMovement`.
5. **Deep vs shallow copy:**
   - `Simulation.deepCopy()`, `Army.deepCopy()`, `Unit.deepCopy()` and `Grid.copyTerrain()` make deep copies.
   - The immutable `Camp` is shared on purpose (shallow) and documented.
   - Phase 1 and Phase 2 start from identical copies.
6. **Randomness:** every random value is drawn inside a window in `Config`.
   - Random events: reinforcements, earthquakes, floods, mana storms and an alien invasion (`AlienInvasion`).
   - Events use their own random generator, so every policy set gets the same events at the same minutes.
   - The same seed gives the same battle.
7. **User options during the loop:** toggle policies, force a quake, flood or reinforcement, view the map, run to the end.
8. **Tables + improvement %:** `BattleReport`, `FactorAnalysis`, `OutputGenerator`.
9. **Javadoc:** run `javadoc -d docs -author -sourcepath src/main/java -subpackages war`. The GUI package needs JavaFX on the classpath.

## Team ownership (`@author` tags)

1. **Engineer 1 (leader):** `world`, `events`, `Scenario`, UML.
2. **Engineer 2:** `units`, `spells`.
3. **Engineer 3:** `army`, `policies`, `Simulation`, `Main`, `ConsoleMenu`, `Config`.
4. **Engineer 4:** `report`, `gui`, sprites.

Replace "Engineer N" with real names in all `@author` tags. Everyone must be able to explain the whole code at the demo.

## Tested here

1. 450 automatic battles (all scenarios, 3 policy sets, 30 seeds): no exceptions, HP always within limits, grid and units always consistent. Recording actions for the GUI does not change any result.
2. The same seed gives the identical result. Changing a deep copy never changes the original. The triage queue picks the most critical patient first.
3. **10 output files:** each file's campaign (5 scenarios x 3 battles = 15 battles) improves in all 10 (17.6% to 43.7%).
   - Single battles are much noisier and can go either way.
   - Over 30 test campaigns the average improvement was 28%, with the smallest at 6.4% and none negative.
   - The files label single-battle results as such. Never edit numbers by hand.

## Files

1. `uml/class-diagram.mmd` + `.png`: the UML.
2. `SPRITE_PROMPTS.md`: prompts for an image AI to replace the placeholder PNGs.
3. `output/`: sample Phase 1 and Phase 2 battles, the factor analysis and the 10 required run files.
