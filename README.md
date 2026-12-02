# Life of Cork

A 2D top-down game in Java, in the style of old Pokémon games. You play Cork, a medical lab scientist in a VA hospital blood bank. Cork wears a badge that says **CORK**.

## Run it
Needs Java 11 or newer (JDK).

- macOS/Linux: `./run.sh`
- Windows: double-click `run.bat`
- Manual: `javac -d out src/*.java && java -cp out LifeOfCork`

## Play in a browser
Anyone can play it at https://the-ponderdome.github.io/life-of-cork/ (best on a PC with a keyboard). Every push to `main` that changes `web/` publishes it again.

To play a local copy, run `./play-web.sh`. It opens http://localhost:8765. The first load takes about 30 seconds, because the browser downloads a Java runtime ([CheerpJ](https://cheerpj.com), free for personal use). Needs `python3` and internet.

After you change the code, run `./build-web.sh` to rebuild `web/life-of-cork.jar` (needs a JDK 17 or newer).

## Controls
| Key | Action |
|---|---|
| Arrows / WASD | Walk |
| Z / Enter / Space | Interact / confirm |
| X / Esc | Back / cancel |
| P | Pause |

## How a shift works
Orders show up on the board on the right. Each one needs one unit of red cells, ready before its deadline. Walk back and forth between the stations:

1. **ORDERS**: check the order against the specimen tube label (name, MRN, DOB). If they don't match, reject the tube and a new one gets drawn.
2. **TYPE**: read the forward and reverse ABO/Rh typing, then the antibody screen.
3. **FRIDGE**: pick a compatible donor unit. Watch Rh, and pick antigen-negative units when the patient has an antibody.
4. **XMATCH**: read the crossmatch. Any reaction means it's incompatible, so swap the unit.
5. **RELEASE**: label the unit and release it to the floor.

**Strikes:** releasing the wrong blood, accepting a mislabeled tube, or missing a deadline. Five strikes and Cork is fired.

**Break room:** the only thing to do there is sit in the chair. Cork daydreams about swinging in a hammock, loses about 40 minutes, and misses a blood prep.
