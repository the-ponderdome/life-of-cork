import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public class GamePanel extends JPanel implements KeyListener {
    static final int T = Art.T, MW = 20, MH = 12;
    static final int MAPW = MW * T, MAPH = MH * T, HUDW = 300;
    static final int W = MAPW + HUDW, H = MAPH;

    static final double SHIFT_START = 7 * 60, SHIFT_END = 15 * 60, LAST_ORDER = 14 * 60;
    static final double MIN_PER_SEC = 1.2;     // game minutes per real second
    static final double STEP_TIME = 0.17;      // seconds per tile walked
    static final double DREAM_TIME = 6.5;      // real seconds Cork daydreams
    static final double DREAM_MINUTES = 40;    // game minutes lost daydreaming
    static final int MAX_STRIKES = 5;

    static final String[] MAP = {
            "####################",
            "#wOwwwTwwmXw#wwhwvw#",
            "#...........#,,,,,,#",
            "#...........#,,,,,,#",
            "#...........D,,,c,,#",
            "#...bbbb....#,,,C,,#",
            "#...bbbb....#,,,,,,#",
            "#...........#,,,,,,#",
            "#p..........#kk,,,,#",
            "#...........#,,,,,p#",
            "#.R......FF.#,,,,,,#",
            "####################",
    };
    static final int[] DX = {0, 0, -1, 1}, DY = {1, -1, 0, 0};

    enum State { TITLE, HOWTO, PLAY, DAYEND, FIRED }

    State state = State.TITLE;
    final Random rng = new Random();
    double anim;

    // shift
    int day = 1, strikes = 0, score = 0;
    int releasedToday, missedToday, wrongToday, totalReleased;
    double clock = SHIFT_START, nextSpawn;
    final List<Order> orders = new ArrayList<>();
    int nextId = 1;
    boolean firing;
    boolean paused;

    // player
    int px = 6, py = 3, tx, ty, facing = 0, stepCount;
    boolean moving;
    double moveT, turnDelay, blinkT = 3;

    // break room
    double dream;
    boolean sitting;

    // effects
    double strikeFlash;
    String toast;
    double toastT;

    // dialogs
    final LinkedList<Dialog> dialogs = new LinkedList<>();
    int insertPos = -1;

    final Set<Integer> held = new HashSet<>();
    long lastNanos;

    static final Font MONO = new Font("Monospaced", Font.BOLD, 15);
    static final Font UI = new Font("SansSerif", Font.BOLD, 13);
    static final Font UI_SMALL = new Font("SansSerif", Font.PLAIN, 11);

    GamePanel() {
        setPreferredSize(new Dimension(W, H));
        setBackground(Color.BLACK);
        setFocusable(true);
        addKeyListener(this);
    }

    void start() {
        requestFocusInWindow();
        lastNanos = System.nanoTime();
        new javax.swing.Timer(16, e -> {
            long now = System.nanoTime();
            double dt = Math.min(0.05, (now - lastNanos) / 1e9);
            lastNanos = now;
            update(dt);
            repaint();
        }).start();
    }

    // ================================================================ setup
    void newGame() {
        day = 1; strikes = 0; score = 0; totalReleased = 0; firing = false;
        startDay();
    }

    void startDay() {
        clock = SHIFT_START;
        orders.clear();
        dialogs.clear();
        releasedToday = missedToday = wrongToday = 0;
        px = 6; py = 3; facing = 0; moving = false; sitting = false; dream = 0;
        nextSpawn = SHIFT_START + 3;
        state = State.PLAY;
        say("VA MEDICAL CENTER - TRANSFUSION SERVICE\nDay " + day + ". Cork clips on his badge and clocks in at 07:00.",
                "Orders will pop up on the board to the right. Work each one through\nall 5 stations before its deadline:\n"
                        + " 1 ORDERS  ->  2 TYPE  ->  3 FRIDGE  ->  4 XMATCH  ->  5 RELEASE",
                "Wrong blood or a missed prep = a STRIKE. Five strikes and you're fired.\n"
                        + "(And maybe stay out of that comfy chair in the break room...)");
    }

    // ================================================================ dialogs
    Dialog say(String... pages) {
        Dialog d = new Dialog(pages);
        push(d);
        return d;
    }

    Dialog ask(String text, String[] options, int cancelIndex, IntConsumer cb) {
        Dialog d = new Dialog(text);
        d.options = options;
        d.cancelIndex = cancelIndex;
        d.onChoose = cb;
        push(d);
        return d;
    }

    void push(Dialog d) {
        if (insertPos >= 0) dialogs.add(insertPos++, d);
        else dialogs.add(d);
    }

    void finishDialog(Dialog d, int choice) {
        dialogs.remove(d);
        insertPos = 0;
        try {
            if (d.options != null && d.onChoose != null) d.onChoose.accept(choice);
            if (d.onDone != null) d.onDone.run();
        } finally {
            insertPos = -1;
        }
    }

    void dialogConfirm(boolean cancel) {
        Dialog d = dialogs.peekFirst();
        if (d == null) return;
        if (!d.pageDone()) { d.shown = d.current().length(); return; }
        if (d.showingOptions()) {
            if (cancel) {
                if (d.cancelIndex >= 0) finishDialog(d, d.cancelIndex);
            } else finishDialog(d, d.sel);
            return;
        }
        if (!d.lastPage()) { d.page++; d.shown = 0; return; }
        finishDialog(d, -1);
    }

    // ================================================================ update
    void update(double dt) {
        anim += dt;
        if (strikeFlash > 0) strikeFlash -= dt;
        if (toastT > 0) toastT -= dt;
        blinkT -= dt;
        if (blinkT < -0.12) blinkT = 2 + rng.nextDouble() * 3;
        if (state != State.PLAY || paused) return;

        Dialog d = dialogs.peekFirst();
        if (d != null && !d.pageDone()) d.shown += dt * 110;

        if (dream > 0) {
            dream -= dt;
            clock = Math.min(SHIFT_END, clock + DREAM_MINUTES / DREAM_TIME * dt);
            if (dream <= 0) wakeUp();
            return;
        }

        if (!firing && clock < SHIFT_END) {
            clock = Math.min(SHIFT_END, clock + dt * MIN_PER_SEC);
            tickOrders();
        }

        if (d == null) updateMovement(dt);

        if (clock >= SHIFT_END && dialogs.isEmpty() && !firing && !moving) {
            state = State.DAYEND;
        }
    }

    void tickOrders() {
        for (Order o : orders) {
            if (o.recollectAt >= 0 && clock >= o.recollectAt) {
                o.recollectAt = -1;
                o.specName = o.name; o.specMrn = o.mrn; o.specDob = o.dob; o.mismatch = false;
                showToast("New specimen arrived for " + o.name);
            }
        }
        if (clock >= nextSpawn && clock < LAST_ORDER) {
            if (orders.size() < 4) {
                Order o = new Order(nextId++, clock, day, rng);
                orders.add(o);
                showToast("NEW " + o.priority + " ORDER: " + o.name);
            }
            double base = Math.max(20, 46 - (day - 1) * 6);
            nextSpawn = clock + base * (0.75 + rng.nextDouble() * 0.5);
        }
        expireOrders();
    }

    /** Removes overdue orders, giving a strike for each. Returns how many were missed. */
    int expireOrders() {
        int n = 0;
        for (Iterator<Order> it = orders.iterator(); it.hasNext(); ) {
            Order o = it.next();
            if (clock >= o.deadline && clock < SHIFT_END) {
                it.remove();
                n++;
                missedToday++;
                strike("MISSED PREP! " + o.name + "'s " + o.priority + " unit wasn't ready by "
                        + fmtTime(o.deadline) + ".\nThe floor had to call the supervisor.");
            }
        }
        return n;
    }

    void updateMovement(double dt) {
        if (moving) {
            moveT += dt / STEP_TIME;
            if (moveT >= 1) {
                px = tx; py = ty; moving = false; moveT = 0;
                stepCount++;
            } else return;
        }
        int dir = heldDir();
        if (dir < 0) { turnDelay = 0; return; }
        if (dir != facing) {
            facing = dir;
            turnDelay = 0.06;
            return;
        }
        if (turnDelay > 0) { turnDelay -= dt; return; }
        int nx = px + DX[dir], ny = py + DY[dir];
        if (walkable(nx, ny)) {
            tx = nx; ty = ny; moving = true; moveT = 0;
        }
    }

    int heldDir() {
        if (held.contains(KeyEvent.VK_DOWN) || held.contains(KeyEvent.VK_S)) return 0;
        if (held.contains(KeyEvent.VK_UP) || held.contains(KeyEvent.VK_W)) return 1;
        if (held.contains(KeyEvent.VK_LEFT) || held.contains(KeyEvent.VK_A)) return 2;
        if (held.contains(KeyEvent.VK_RIGHT) || held.contains(KeyEvent.VK_D)) return 3;
        return -1;
    }

    char tile(int x, int y) {
        if (x < 0 || y < 0 || x >= MW || y >= MH) return '#';
        return MAP[y].charAt(x);
    }

    boolean walkable(int x, int y) {
        char c = tile(x, y);
        return c == '.' || c == ',' || c == 'D';
    }

    void showToast(String s) { toast = s; toastT = 3.0; }

    // ================================================================ strikes
    void strike(String reason) {
        if (firing) return;
        strikes++;
        strikeFlash = 0.8;
        String boss;
        switch (strikes) {
            case 1: boss = "SUPERVISOR: \"Cork. That's strike one. Let's tighten it up.\""; break;
            case 2: boss = "SUPERVISOR: \"Strike two, Cork. Patients are counting on us.\""; break;
            case 3: boss = "SUPERVISOR: \"Three strikes. I'm writing this one up.\""; break;
            case 4: boss = "SUPERVISOR: \"FOUR. One more and you're done here, Cork.\""; break;
            default: boss = "SUPERVISOR: \"That's five, Cork. Hand over the badge.\"";
        }
        Dialog d = say("!! STRIKE " + strikes + " of " + MAX_STRIKES + " !!\n" + reason, boss);
        d.alert = true;
        if (strikes >= MAX_STRIKES) {
            firing = true;
            d.onDone = () -> state = State.FIRED;
        }
    }

    boolean alive(Order o) {
        if (orders.contains(o)) return true;
        say("Too late - that order is no longer active.");
        return false;
    }

    // ================================================================ interaction
    void interact() {
        if (moving) return;
        int fx = px + DX[facing], fy = py + DY[facing];
        switch (tile(fx, fy)) {
            case 'O': stationOrders(); break;
            case 'T': stationTyping(); break;
            case 'F': stationFridge(); break;
            case 'X': stationXmatch(); break;
            case 'R': stationRelease(); break;
            case 'C': sitInChair(); break;
            case 'm': say("The wall clock reads " + fmtTime(clock) + ". Tick, tock."); break;
            case 'b': say("The lab bench. Pipettes, tube racks, a microscope. Cork's home turf."); break;
            default: break;
        }
    }

    void chooseOrder(int stage, String none, Consumer<Order> cb) {
        List<Order> el = new ArrayList<>();
        for (Order o : orders) if (o.stage == stage && !(stage == 0 && o.recollectAt >= 0)) el.add(o);
        el.sort(Comparator.comparingDouble(o -> o.deadline));
        if (el.isEmpty()) { say(none); return; }
        if (el.size() == 1) { cb.accept(el.get(0)); return; }
        String[] opts = new String[el.size() + 1];
        for (int i = 0; i < el.size(); i++) {
            Order o = el.get(i);
            opts[i] = String.format("#%d %-16s %s", o.id, o.name, o.priority);
        }
        opts[el.size()] = "Cancel";
        ask("Which patient are you working on?", opts, el.size(), i -> {
            if (i >= 0 && i < el.size() && alive(el.get(i))) cb.accept(el.get(i));
        });
    }

    // ---- 1. verify order & specimen
    void stationOrders() {
        boolean waiting = orders.stream().anyMatch(o -> o.stage == 0 && o.recollectAt >= 0);
        chooseOrder(0, waiting ? "ORDER DESK: Waiting on a recollected specimen from the floor."
                : "ORDER DESK: No new orders. Nice and quiet... for now.", this::verify);
    }

    void verify(Order o) {
        String txt = String.format(
                "ORDER #%d  [%s]  1 unit RBC  - %s%n"
                        + "  ORDER    : %-17s MRN %s  DOB %s%n"
                        + "  SPECIMEN : %-17s MRN %s  DOB %s%n%n"
                        + "Do the order and the tube label match EXACTLY?",
                o.id, o.priority, o.reason, o.name, o.mrn, o.dob, o.specName, o.specMrn, o.specDob);
        ask(txt, new String[]{"Accept specimen", "Reject - recollect", "Back"}, 2, i -> {
            if (!alive(o)) return;
            if (i == 0) {
                if (o.mismatch) {
                    orders.remove(o);
                    wrongToday++;
                    strike("Cork accepted a MISLABELED specimen for " + o.name + ".\n"
                            + "Wrong-blood-in-tube! That could've been a fatal transfusion.");
                } else {
                    o.stage = 1;
                    say("Specimen verified for " + o.name + ".\nNext: TYPE & SCREEN at the analyzer (2).");
                }
            } else if (i == 1) {
                o.recollectAt = clock + 15;
                if (o.mismatch) {
                    score += 25;
                    say("Good catch, Cork! The labels don't match.\n"
                            + "Phlebotomy is redrawing the patient. (~15 min, +25 pts)");
                } else {
                    say("Hmm... those labels actually matched.\n"
                            + "The patient gets stuck again for nothing. (~15 min lost)");
                }
            }
        });
    }

    // ---- 2. ABO/Rh typing and antibody screen
    void stationTyping() {
        chooseOrder(1, "ANALYZER: No verified specimens waiting for type & screen.", this::typeAndScreen);
    }

    void typeAndScreen(Order o) {
        String txt = String.format(
                "TYPE & SCREEN - %s  (MRN %s)%n"
                        + "  FORWARD:  Anti-A %s   Anti-B %s   Anti-D %s%n"
                        + "  REVERSE:  A1 cells %s   B cells %s%n%n"
                        + "Interpret the ABO/Rh type:",
                o.name, o.mrn, Order.rx(o.fwd[0]), Order.rx(o.fwd[1]), Order.rx(o.fwd[2]),
                Order.rx(o.rev[0]), Order.rx(o.rev[1]));
        String[] opts = Arrays.copyOf(Order.TYPE_OPTIONS, Order.TYPE_OPTIONS.length + 1);
        opts[opts.length - 1] = "Back";
        ask(txt, opts, opts.length - 1, i -> {
            if (i < 0 || i >= Order.TYPE_OPTIONS.length || !alive(o)) return;
            o.interpType = Order.TYPE_OPTIONS[i];
            String s2 = String.format(
                    "ANTIBODY SCREEN - %s   (typed as %s)%n"
                            + "  Screen cell I: %s   Screen cell II: %s   Auto control: 0%n%n"
                            + "Interpret the antibody screen:",
                    o.name, o.interpType, Order.rx(o.sc1), Order.rx(o.sc2));
            ask(s2, new String[]{"Negative", "Positive"}, -1, j -> {
                if (!alive(o)) return;
                o.screenCalled = true;
                if (j == 1) {
                    if (o.antibody != null) {
                        o.knownAb = o.antibody;
                        String ag = Order.agName(o.antibody);
                        say("Antibody ID panel... anti-" + ag + " identified!\n"
                                + "This patient needs " + ag + "-NEGATIVE red cells.");
                    } else {
                        o.deadline -= 8;
                        say("The ID panel came back clean - that screen was negative.\n"
                                + "You burned 8 minutes on a panel nobody needed.");
                    }
                }
                o.stage = 2;
                say("Type & screen done for " + o.name + ".\nNext: pull a unit from the FRIDGE (3).");
            });
        });
    }

    // ---- 3. pick a donor unit
    void stationFridge() {
        chooseOrder(2, "FRIDGE: Brrr. Nobody is ready for a unit yet.", this::pickUnit);
    }

    void pickUnit(Order o) {
        if (o.stock == null || o.stock.size() < 3) o.stock = o.makeStock(rng);
        String ab = o.knownAb != null ? "anti-" + Order.agName(o.knownAb) + " (need antigen-NEG)" : "screen NEG";
        String txt = "BLOOD FRIDGE - " + o.name + "\n  Your type call: " + o.interpType + "    Antibody: " + ab
                + "\n\nPick a red cell unit to crossmatch:";
        String[] opts = new String[o.stock.size() + 1];
        for (int i = 0; i < o.stock.size(); i++) {
            Unit u = o.stock.get(i);
            opts[i] = String.format("%s  %-6s  %s", u.id, u.typeStr(), u.agStr());
        }
        opts[o.stock.size()] = "Back";
        ask(txt, opts, o.stock.size(), i -> {
            if (i < 0 || i >= o.stock.size() || !alive(o)) return;
            o.unit = o.stock.remove(i);
            o.xmIS = null;
            o.stage = 3;
            say("Pulled unit " + o.unit.id + " (" + o.unit.typeStr() + ").\nNext: CROSSMATCH at the centrifuge (4).");
        });
    }

    // ---- 4. crossmatch
    void stationXmatch() {
        chooseOrder(3, "CENTRIFUGE: Nothing to crossmatch. It spins anyway.", this::crossmatch);
    }

    void crossmatch(Order o) {
        Unit u = o.unit;
        boolean aboOk = o.aboOk(u), agOk = o.agOk(u);
        if (o.xmIS == null) {
            o.xmIS = aboOk ? "0" : (3 + rng.nextInt(2)) + "+";
            o.xmAHG = (aboOk && agOk) ? "0" : (1 + rng.nextInt(3)) + "+";
        }
        String cc = o.xmAHG.equals("0") ? "2+ (valid)" : "n/a";
        String txt = String.format(
                "CROSSMATCH - %s  x  unit %s (%s)%n"
                        + "  Immediate spin: %s     37C / AHG: %s     Check cells: %s%n%n"
                        + "Is the crossmatch compatible?",
                o.name, u.id, u.typeStr(), o.xmIS, o.xmAHG, cc);
        ask(txt, new String[]{"Compatible", "Incompatible - return unit", "Back"}, 2, i -> {
            if (!alive(o)) return;
            if (i == 0) {
                o.stage = 4;
                say("Crossmatch signed off.\nNext: LABEL & RELEASE at the pickup window (5).");
            } else if (i == 1) {
                boolean reallyOk = aboOk && agOk;
                o.unit = null;
                o.stage = 2;
                if (reallyOk) {
                    say("That crossmatch was actually compatible - no agglutination.\n"
                            + "Unit returned anyway. Back to the FRIDGE (3).");
                } else {
                    score += 25;
                    say("Sharp eyes! Incompatible unit quarantined. (+25 pts)\nGrab a different one from the FRIDGE (3).");
                }
            }
        });
    }

    // ---- 5. label & release
    void stationRelease() {
        chooseOrder(4, "PICKUP WINDOW: Nothing ready to release. A nurse taps the bell anyway.", this::release);
    }

    void release(Order o) {
        Unit u = o.unit;
        String txt = String.format(
                "TRANSFUSION TAG - %s   MRN %s   [%s]%n"
                        + "  Unit %s   %s   %s%n"
                        + "  Patient type (your call): %s   Crossmatch: compatible%n%n"
                        + "Print the label and release this unit to the floor?",
                o.name, o.mrn, o.priority, u.id, u.typeStr(), u.agStr(), o.interpType);
        ask(txt, new String[]{"Print label & release", "Back"}, 1, i -> {
            if (i != 0 || !alive(o)) return;
            orders.remove(o);
            if (o.safe(u)) {
                int left = (int) Math.max(0, o.deadline - clock);
                int pts = 100 + left * 2;
                if (o.priority.equals("STAT")) pts = pts * 3 / 2;
                score += pts;
                releasedToday++;
                totalReleased++;
                say("*ding* Unit " + u.id + " released for " + o.name + " with " + left + " min to spare.\n"
                        + "The nurse gives Cork a thumbs-up. (+" + pts + " pts)");
            } else {
                wrongToday++;
                String why;
                if (!o.aboOk(u)) why = "ABO-INCOMPATIBLE! A " + u.typeStr() + " unit for a " + o.trueType() + " patient.";
                else if (!o.rhOk(u)) why = "Rh-POSITIVE unit for an Rh-NEGATIVE patient (" + o.trueType() + ").";
                else why = "Unit was " + Order.agName(o.antibody) + "-POSITIVE but the patient has anti-"
                            + Order.agName(o.antibody) + "!";
                strike("WRONG BLOOD prepped for " + o.name + ".\n" + why);
            }
        });
    }

    // ---- break room
    void sitInChair() {
        sitting = true;
        dream = DREAM_TIME;
    }

    void wakeUp() {
        sitting = false;
        dream = 0;
        say("...!\nCork jolts awake. The wall clock says " + fmtTime(clock) + ". How long was he out?!");
        int missed = clock < SHIFT_END ? expireOrders() : 0;
        if (missed == 0) {
            Order victim = null;
            for (Order o : orders) if (victim == null || o.deadline < victim.deadline) victim = o;
            if (victim == null) {
                victim = new Order(nextId++, clock - 30, day, rng);
                victim.priority = "STAT";
            }
            orders.remove(victim);
            missedToday++;
            strike("While Cork daydreamed about a hammock, " + victim.name + "'s " + victim.priority
                    + "\nblood prep was MISSED. The floor called three times.");
        }
    }

    // ================================================================ input
    @Override public void keyPressed(KeyEvent e) {
        int k = e.getKeyCode();
        boolean first = held.add(k);
        if (!first) {
            // allow key-repeat only for menu navigation
            if (k != KeyEvent.VK_UP && k != KeyEvent.VK_DOWN && k != KeyEvent.VK_W && k != KeyEvent.VK_S) return;
        }
        boolean confirm = k == KeyEvent.VK_Z || k == KeyEvent.VK_ENTER || k == KeyEvent.VK_SPACE || k == KeyEvent.VK_E;
        boolean cancel = k == KeyEvent.VK_X || k == KeyEvent.VK_ESCAPE || k == KeyEvent.VK_BACK_SPACE;

        switch (state) {
            case TITLE:
                if (confirm) state = State.HOWTO;
                return;
            case HOWTO:
                if (confirm) newGame();
                return;
            case DAYEND:
                if (confirm) { day++; startDay(); }
                return;
            case FIRED:
                if (confirm) state = State.TITLE;
                return;
            default:
        }

        if (k == KeyEvent.VK_P || (k == KeyEvent.VK_ESCAPE && dialogs.isEmpty() && dream <= 0)) {
            paused = !paused;
            return;
        }
        if (paused || dream > 0) return;

        Dialog d = dialogs.peekFirst();
        if (d != null) {
            if (d.showingOptions()) {
                int n = d.options.length;
                if (k == KeyEvent.VK_UP || k == KeyEvent.VK_W) { d.sel = (d.sel + n - 1) % n; return; }
                if (k == KeyEvent.VK_DOWN || k == KeyEvent.VK_S) { d.sel = (d.sel + 1) % n; return; }
            }
            if (first && (confirm || cancel)) dialogConfirm(cancel && !confirm);
            return;
        }
        if (first && confirm) interact();
    }

    @Override public void keyReleased(KeyEvent e) { held.remove(e.getKeyCode()); }
    @Override public void keyTyped(KeyEvent e) { }

    // ================================================================ render
    @Override protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        render((Graphics2D) g0);
    }

    void render(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        switch (state) {
            case TITLE: drawTitle(g); break;
            case HOWTO: drawHowTo(g); break;
            case PLAY: drawPlay(g); break;
            case DAYEND: drawPlay(g); drawDayEnd(g); break;
            case FIRED: drawFired(g); break;
        }
    }

    void drawPlay(Graphics2D g) {
        drawMap(g);
        drawStationBadges(g);
        drawPlayer(g);
        if (sitting) {
            int cx = 16 * T, cy = 5 * T;
            Art.thoughtBubble(g, cx + T / 2 + 6, cy - 8, DREAM_TIME - dream, MAPW);
            g.setFont(UI);
            String s = "Cork is daydreaming...  " + fmtTime(clock);
            drawBanner(g, s, MAPH - 40, new Color(0x4A148C));
        }
        if (toastT > 0 && toast != null && dialogs.isEmpty()) {
            float a = (float) Math.min(1, toastT);
            Composite c = g.getComposite();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
            drawBanner(g, toast, 8, new Color(0x0D47A1));
            g.setComposite(c);
        }
        drawDialog(g);
        if (strikeFlash > 0) {
            g.setColor(new Color(1f, 0f, 0f, (float) Math.min(0.45, strikeFlash * 0.6)));
            g.fillRect(0, 0, MAPW, MAPH);
        }
        drawHud(g);
        if (paused) {
            g.setColor(new Color(0, 0, 0, 150));
            g.fillRect(0, 0, W, H);
            g.setColor(Color.WHITE);
            g.setFont(new Font("Monospaced", Font.BOLD, 40));
            center(g, "PAUSED", W / 2, H / 2);
            g.setFont(UI);
            center(g, "Press P to resume", W / 2, H / 2 + 34);
        }
    }

    void drawBanner(Graphics2D g, String s, int y, Color bg) {
        g.setFont(UI);
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(s) + 30;
        int x = (MAPW - w) / 2;
        g.setColor(bg);
        g.fillRoundRect(x, y, w, 28, 12, 12);
        g.setColor(Color.WHITE);
        g.drawRoundRect(x, y, w, 28, 12, 12);
        g.drawString(s, x + 15, y + 19);
    }

    void drawMap(Graphics2D g) {
        for (int r = 0; r < MH; r++) {
            for (int c = 0; c < MW; c++) {
                int x = c * T, y = r * T;
                char ch = tile(c, r);
                boolean br = c > 12;
                switch (ch) {
                    case '#': Art.wallTop(g, x, y); break;
                    case 'w': Art.wallFace(g, x, y, br); drawWallDecor(g, c, r, x, y); break;
                    case '.': Art.floorLab(g, x, y, c, r); break;
                    case ',': Art.floorBreak(g, x, y, c, r); break;
                    case 'D': Art.door(g, x, y, c, r); break;
                    case 'O': Art.wallFace(g, x, y, false); Art.orderDesk(g, x, y, anim); break;
                    case 'T': Art.wallFace(g, x, y, false); Art.analyzer(g, x, y, anim); break;
                    case 'X': Art.wallFace(g, x, y, false); Art.centrifuge(g, x, y, anim); break;
                    case 'm': Art.wallFace(g, x, y, false); Art.wallClock(g, x, y, clock); break;
                    case 'h': Art.wallFace(g, x, y, true); Art.poster(g, x, y, "beach"); break;
                    case 'v': Art.wallFace(g, x, y, true); Art.vending(g, x, y, anim); break;
                    case 'R': Art.floorLab(g, x, y, c, r); Art.releaseWindow(g, x, y); break;
                    case 'F':
                        if (tile(c - 1, r) != 'F') { Art.floorLab(g, x, y, c, r); Art.floorLab(g, x + T, y, c + 1, r); Art.fridge(g, x, y); }
                        break;
                    case 'b': {
                        Art.floorLab(g, x, y, c, r);
                        int idx = (c - 4) + (r - 5) * 4;
                        Art.bench(g, x, y, idx == 0 ? 0 : idx == 6 ? 2 : idx == 3 ? 3 : 1);
                        break;
                    }
                    case 'c': Art.floorBreak(g, x, y, c, r); Art.table(g, x, y); break;
                    case 'C': Art.floorBreak(g, x, y, c, r); if (!sitting) Art.chair(g, x, y); break;
                    case 'k': Art.floorBreak(g, x, y, c, r); Art.couch(g, x, y, tile(c - 1, r) != 'k'); break;
                    case 'p':
                        if (br) Art.floorBreak(g, x, y, c, r); else Art.floorLab(g, x, y, c, r);
                        Art.plant(g, x, y);
                        break;
                    default: Art.floorLab(g, x, y, c, r);
                }
            }
        }
        // signs
        Color lab = new Color(0xB71C1C), brk = new Color(0x5D4037);
        Art.sign(g, 2 * T + T / 2, 14, "1 ORDERS", lab);
        Art.sign(g, 6 * T + T / 2, 14, "2 TYPE", lab);
        Art.sign(g, 10 * T + T / 2, 14, "4 XMATCH", lab);
        Art.sign(g, 9 * T + T, 11 * T + 14, "3 FRIDGE", lab);
        Art.sign(g, 2 * T + T / 2, 11 * T + 14, "5 RELEASE", lab);
        Art.sign(g, 6 * T, 11 * T + 14, "VA BLOOD BANK", new Color(0x1A237E));
        Art.sign(g, 16 * T, 14, "BREAK ROOM", brk);
    }

    void drawWallDecor(Graphics2D g, int c, int r, int x, int y) {
        if (r != 1) return;
        if (c == 4) Art.poster(g, x, y, "abo");
        if (c == 8) Art.poster(g, x, y, "drop");
    }

    /** Small bouncing counters over each station showing how many orders wait there. */
    void drawStationBadges(Graphics2D g) {
        int[][] st = {{2, 1}, {6, 1}, {10, 10}, {10, 1}, {2, 10}};
        for (int s = 0; s < 5; s++) {
            int n = 0;
            for (Order o : orders) if (o.stage == s && !(s == 0 && o.recollectAt >= 0)) n++;
            if (n == 0) continue;
            int x = st[s][0] * T + T - 4, y = st[s][1] * T + 6;
            y += (int) (Math.sin(anim * 5 + s) * 3);
            g.setColor(new Color(0xFFD600));
            g.fillOval(x - 10, y - 10, 20, 20);
            g.setColor(new Color(0x3E2723));
            g.drawOval(x - 10, y - 10, 20, 20);
            g.setFont(UI);
            center(g, "!" + (n > 1 ? n : ""), x, y + 5);
        }
    }

    void drawPlayer(Graphics2D g) {
        boolean blink = blinkT < 0;
        if (sitting) {
            Art.chair(g, 16 * T, 5 * T);
            Art.cork(g, 16 * T + 6, 5 * T - 6, 0, 0, true, true);
            return;
        }
        double fx = px, fy = py;
        int frame = 0;
        if (moving) {
            fx = px + (tx - px) * moveT;
            fy = py + (ty - py) * moveT;
            frame = moveT < 0.5 ? (stepCount % 2 == 0 ? 1 : 2) : 0;
        }
        int sx = (int) Math.round(fx * T) + 6, sy = (int) Math.round(fy * T) - 10;
        Art.cork(g, sx, sy, facing, frame, blink, false);
    }

    void drawDialog(Graphics2D g) {
        Dialog d = dialogs.peekFirst();
        if (d == null) return;
        String text = d.current();
        int len = (int) Math.min(text.length(), d.shown);
        String[] all = text.split("\n", -1);
        int lines = Math.max(3, all.length);
        int lineH = 20;
        int bh = lines * lineH + 30, bw = MAPW - 24, bx = 12, by = MAPH - bh - 10;

        g.setColor(new Color(0, 0, 0, 90));
        g.fillRoundRect(bx + 4, by + 4, bw, bh, 18, 18);
        g.setColor(d.alert ? new Color(0xFFEBEE) : Color.WHITE);
        g.fillRoundRect(bx, by, bw, bh, 18, 18);
        g.setStroke(new BasicStroke(4));
        g.setColor(d.alert ? new Color(0xB71C1C) : new Color(0x2B3A55));
        g.drawRoundRect(bx, by, bw, bh, 18, 18);
        g.setStroke(new BasicStroke(2));
        g.setColor(d.alert ? new Color(0xEF9A9A) : new Color(0x7FA6D9));
        g.drawRoundRect(bx + 6, by + 6, bw - 12, bh - 12, 12, 12);
        g.setStroke(new BasicStroke(1));

        g.setFont(MONO);
        g.setColor(new Color(0x202020));
        int shown = 0;
        for (int i = 0; i < all.length; i++) {
            String ln = all[i];
            int take = Math.max(0, Math.min(ln.length(), len - shown));
            g.drawString(ln.substring(0, take), bx + 20, by + 26 + i * lineH);
            shown += ln.length() + 1;
        }
        if (d.pageDone() && !d.showingOptions() && ((int) (anim * 3)) % 2 == 0) {
            int ax = bx + bw - 28, ay = by + bh - 20;
            g.setColor(new Color(0xC62828));
            g.fillPolygon(new int[]{ax, ax + 12, ax + 6}, new int[]{ay, ay, ay + 8}, 3);
        }

        if (d.showingOptions()) {
            g.setFont(MONO);
            FontMetrics fm = g.getFontMetrics();
            int ow = 0;
            for (String o : d.options) ow = Math.max(ow, fm.stringWidth(o));
            ow += 56;
            int oh = d.options.length * 24 + 18;
            int ox = bx + bw - ow, oy = by - oh - 6;
            g.setColor(new Color(0, 0, 0, 90));
            g.fillRoundRect(ox + 4, oy + 4, ow, oh, 14, 14);
            g.setColor(Color.WHITE);
            g.fillRoundRect(ox, oy, ow, oh, 14, 14);
            g.setStroke(new BasicStroke(4));
            g.setColor(new Color(0x2B3A55));
            g.drawRoundRect(ox, oy, ow, oh, 14, 14);
            g.setStroke(new BasicStroke(1));
            for (int i = 0; i < d.options.length; i++) {
                int yy = oy + 28 + i * 24;
                if (i == d.sel) {
                    g.setColor(new Color(0xE3F2FD));
                    g.fillRect(ox + 8, yy - 17, ow - 16, 22);
                    g.setColor(new Color(0xC62828));
                    g.fillPolygon(new int[]{ox + 14, ox + 14, ox + 24}, new int[]{yy - 13, yy - 1, yy - 7}, 3);
                }
                g.setColor(new Color(0x202020));
                g.drawString(d.options[i], ox + 32, yy);
            }
        }
    }

    void drawHud(Graphics2D g) {
        int x0 = MAPW;
        g.setColor(new Color(0x141A2E));
        g.fillRect(x0, 0, HUDW, H);
        g.setColor(new Color(0xB71C1C));
        g.fillRect(x0, 0, 4, H);

        g.setColor(Color.WHITE);
        g.setFont(new Font("Monospaced", Font.BOLD, 22));
        g.drawString("LIFE OF CORK", x0 + 18, 30);
        g.setFont(UI_SMALL);
        g.setColor(new Color(0x9FA8DA));
        g.drawString("VA Medical Center - Transfusion Service", x0 + 18, 46);

        // clock + day
        g.setFont(new Font("Monospaced", Font.BOLD, 30));
        g.setColor(new Color(0x69F0AE));
        g.drawString(fmtTime(clock), x0 + 18, 84);
        g.setFont(UI);
        g.setColor(Color.WHITE);
        g.drawString("DAY " + day, x0 + 130, 68);
        g.drawString("SCORE " + score, x0 + 130, 86);
        double prog = (clock - SHIFT_START) / (SHIFT_END - SHIFT_START);
        g.setColor(new Color(0x303A5C));
        g.fillRect(x0 + 18, 94, HUDW - 36, 6);
        g.setColor(new Color(0x69F0AE));
        g.fillRect(x0 + 18, 94, (int) ((HUDW - 36) * prog), 6);

        // strikes
        g.setFont(UI);
        g.setColor(Color.WHITE);
        g.drawString("STRIKES", x0 + 18, 122);
        for (int i = 0; i < MAX_STRIKES; i++) {
            int bx = x0 + 90 + i * 38, by = 106;
            g.setColor(i < strikes ? new Color(0xB71C1C) : new Color(0x303A5C));
            g.fillRoundRect(bx, by, 30, 22, 6, 6);
            g.setColor(new Color(0x8C9EFF));
            g.drawRoundRect(bx, by, 30, 22, 6, 6);
            if (i < strikes) {
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(3));
                g.drawLine(bx + 9, by + 5, bx + 21, by + 17);
                g.drawLine(bx + 21, by + 5, bx + 9, by + 17);
                g.setStroke(new BasicStroke(1));
            }
        }

        // orders
        g.setColor(Color.WHITE);
        g.setFont(UI);
        g.drawString("ORDERS (" + orders.size() + ")", x0 + 18, 152);
        List<Order> sorted = new ArrayList<>(orders);
        sorted.sort(Comparator.comparingDouble(o -> o.deadline));
        int y = 160;
        if (sorted.isEmpty()) {
            g.setFont(UI_SMALL);
            g.setColor(new Color(0x9FA8DA));
            g.drawString(clock >= LAST_ORDER ? "Shift winding down..." : "No orders yet. Stay sharp.", x0 + 18, y + 20);
        }
        for (Order o : sorted) {
            drawOrderCard(g, o, x0 + 12, y, HUDW - 24);
            y += 84;
        }

        g.setFont(UI_SMALL);
        g.setColor(new Color(0x7986CB));
        g.drawString("Arrows/WASD move   Z/Enter/Space interact", x0 + 18, H - 26);
        g.drawString("X/Esc back   P pause", x0 + 18, H - 10);
    }

    void drawOrderCard(Graphics2D g, Order o, int x, int y, int w) {
        double left = o.deadline - clock;
        g.setColor(left < 12 ? new Color(0x3E1A22) : new Color(0x1F2944));
        g.fillRoundRect(x, y, w, 78, 10, 10);
        Color pc = o.priority.equals("STAT") ? new Color(0xFF5252)
                : o.priority.equals("ASAP") ? new Color(0xFFAB40) : new Color(0x69F0AE);
        g.setColor(pc);
        g.fillRoundRect(x, y, 5, 78, 4, 4);
        g.setFont(UI);
        g.setColor(Color.WHITE);
        g.drawString("#" + o.id + " " + o.name, x + 12, y + 17);
        g.setFont(new Font("SansSerif", Font.BOLD, 10));
        FontMetrics fm = g.getFontMetrics();
        int tw = fm.stringWidth(o.priority) + 10;
        g.setColor(pc);
        g.fillRoundRect(x + w - tw - 6, y + 5, tw, 15, 6, 6);
        g.setColor(Color.BLACK);
        g.drawString(o.priority, x + w - tw - 1, y + 16);

        g.setFont(UI_SMALL);
        boolean urgent = left < 12;
        g.setColor(urgent ? (((int) (anim * 4)) % 2 == 0 ? new Color(0xFF5252) : Color.WHITE) : new Color(0xC5CAE9));
        g.drawString("Due " + fmtTime(o.deadline) + "  (" + (int) Math.max(0, left) + " min left)", x + 12, y + 33);

        String[] steps = {"VERIFY", "TYPE", "UNIT", "XM", "REL"};
        int sw = (w - 24) / 5;
        for (int i = 0; i < 5; i++) {
            int sx = x + 12 + i * sw;
            boolean done = o.stage > i, cur = o.stage == i;
            g.setColor(done ? new Color(0x43A047) : cur ? new Color(0xFFD600) : new Color(0x303A5C));
            g.fillRoundRect(sx, y + 40, sw - 4, 14, 5, 5);
            g.setColor(done || cur ? Color.BLACK : new Color(0x7986CB));
            g.setFont(new Font("SansSerif", Font.BOLD, 9));
            FontMetrics f2 = g.getFontMetrics();
            g.drawString(steps[i], sx + (sw - 4 - f2.stringWidth(steps[i])) / 2, y + 51);
        }
        g.setFont(UI_SMALL);
        g.setColor(new Color(0xE8EAF6));
        String info;
        if (o.recollectAt >= 0) info = "Recollect pending (~" + (int) Math.max(0, o.recollectAt - clock) + " min)";
        else {
            StringBuilder sb = new StringBuilder();
            sb.append(o.reason);
            if (o.interpType != null) sb.append("  |  ").append(o.interpType);
            if (o.knownAb != null) sb.append("  anti-").append(Order.agName(o.knownAb));
            else if (o.screenCalled) sb.append("  scr NEG");
            if (o.unit != null) sb.append("  |  ").append(o.unit.id);
            info = sb.toString();
        }
        g.drawString(info, x + 12, y + 70);
    }

    void drawDayEnd(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 170));
        g.fillRect(0, 0, W, H);
        int bw = 520, bh = 330, bx = (W - bw) / 2, by = (H - bh) / 2;
        g.setColor(new Color(0x1A237E));
        g.fillRoundRect(bx, by, bw, bh, 20, 20);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(3));
        g.drawRoundRect(bx, by, bw, bh, 20, 20);
        g.setStroke(new BasicStroke(1));
        g.setFont(new Font("Monospaced", Font.BOLD, 30));
        center(g, "SHIFT COMPLETE!", W / 2, by + 50);
        g.setFont(new Font("Monospaced", Font.BOLD, 17));
        String[] lines = {
                "Day " + day + " is in the books.",
                "",
                "Units released safely : " + releasedToday,
                "Missed preps          : " + missedToday,
                "Wrong blood / WBIT    : " + wrongToday,
                "Strikes so far        : " + strikes + " / " + MAX_STRIKES,
                "Score                 : " + score,
        };
        for (int i = 0; i < lines.length; i++) center(g, lines[i], W / 2, by + 95 + i * 26);
        g.setColor(new Color(0xFFD600));
        if (((int) (anim * 2)) % 2 == 0) center(g, "Press ENTER to start Day " + (day + 1), W / 2, by + bh - 24);
        Art.cork(g, bx + 30, by + 20, 0, 0, blinkT < 0, false);
    }

    void drawTitle(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 0, new Color(0x4A0D12), 0, H, new Color(0x12060A)));
        g.fillRect(0, 0, W, H);
        // drifting blood drops
        for (int i = 0; i < 18; i++) {
            double x = (i * 173 % W);
            double y = (anim * (20 + i * 3) + i * 97) % (H + 40) - 20;
            g.setColor(new Color(200, 30, 40, 60));
            g.fillOval((int) x, (int) y, 14, 14);
            g.fillPolygon(new int[]{(int) x + 1, (int) x + 7, (int) x + 13}, new int[]{(int) y + 5, (int) y - 8, (int) y + 5}, 3);
        }
        g.setFont(new Font("Monospaced", Font.BOLD, 78));
        g.setColor(new Color(0x000000));
        center(g, "LIFE OF CORK", W / 2 + 5, 125);
        g.setColor(new Color(0xFFF3E0));
        center(g, "LIFE OF CORK", W / 2, 120);
        g.setFont(new Font("SansSerif", Font.BOLD, 18));
        g.setColor(new Color(0xEF9A9A));
        center(g, "A VA Blood Bank Adventure", W / 2, 160);

        // big Cork
        Graphics2D g2 = (Graphics2D) g.create();
        g2.translate(W / 2 - 36 * 3, 185);
        g2.scale(6, 6);
        Art.cork(g2, 0, 0, 0, 0, blinkT < 0, false);
        g2.dispose();
        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g.setColor(new Color(0xFFCDD2));
        center(g, "Meet Cork. Medical lab scientist. Badge-wearer. Hammock enthusiast.", W / 2, 540);
        if (((int) (anim * 2)) % 2 == 0) {
            g.setFont(new Font("Monospaced", Font.BOLD, 22));
            g.setColor(Color.WHITE);
            center(g, "PRESS ENTER", W / 2, 566);
        }
    }

    void drawHowTo(Graphics2D g) {
        g.setColor(new Color(0x10162A));
        g.fillRect(0, 0, W, H);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Monospaced", Font.BOLD, 30));
        center(g, "HOW TO SURVIVE A SHIFT", W / 2, 50);
        g.setFont(new Font("Monospaced", Font.BOLD, 15));
        String[] lines = {
                "Each order needs ONE unit of red cells, ready before its deadline.",
                "Walk Cork back and forth between the 5 stations:",
                "",
                " 1 ORDERS   Verify the order matches the specimen tube label (name, MRN, DOB).",
                "            Mismatch? REJECT it and a new tube gets drawn.",
                " 2 TYPE     Read the forward/reverse typing and antibody screen.",
                "            Anti-A/Anti-B = antigens on cells. A1/B cells = antibodies in plasma.",
                " 3 FRIDGE   Pick a compatible unit. Rh-neg patients need Rh-neg blood.",
                "            Patients with an antibody need antigen-NEGATIVE units.",
                " 4 XMATCH   Read the crossmatch. Any agglutination = incompatible, swap the unit.",
                " 5 RELEASE  Label the unit and release it to the floor.",
                "",
                "STRIKES: releasing wrong blood, accepting a mislabeled tube, or missing a deadline.",
                "Five strikes and Cork is FIRED.",
                "",
                "The break room has a very comfy chair. Sitting in it is... not recommended.",
                "",
                "Controls: Arrows/WASD move   Z/Enter/Space interact   X/Esc back   P pause",
        };
        for (int i = 0; i < lines.length; i++) {
            g.setColor(lines[i].startsWith(" ") ? new Color(0xBBDEFB) : Color.WHITE);
            if (lines[i].startsWith("STRIKES") || lines[i].startsWith("Five")) g.setColor(new Color(0xFF8A80));
            if (lines[i].startsWith("The break")) g.setColor(new Color(0xCE93D8));
            g.drawString(lines[i], 70, 100 + i * 24);
        }
        if (((int) (anim * 2)) % 2 == 0) {
            g.setColor(new Color(0xFFD600));
            g.setFont(new Font("Monospaced", Font.BOLD, 20));
            center(g, "Press ENTER to clock in", W / 2, H - 22);
        }
    }

    void drawFired(Graphics2D g) {
        g.setColor(new Color(0x1A0000));
        g.fillRect(0, 0, W, H);
        g.setFont(new Font("Monospaced", Font.BOLD, 70));
        g.setColor(new Color(0xFF1744));
        center(g, "YOU'RE FIRED,", W / 2, 110);
        center(g, "CORK.", W / 2, 185);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.translate(W / 2 - 36 * 2, 210);
        g2.scale(4, 4);
        Art.cork(g2, 0, 0, 1, 0, false, false); // back turned, walking out
        g2.dispose();
        // the badge left behind on the counter
        Graphics2D g3 = (Graphics2D) g.create();
        g3.translate(W / 2 + 150, 330);
        g3.scale(5, 5);
        Art.badge(g3, 0, 0, 22, 10);
        g3.dispose();
        g.setFont(new Font("SansSerif", Font.ITALIC, 14));
        g.setColor(new Color(0xFFAB91));
        center(g, "(badge left on the counter)", W / 2 + 205, 400);
        g.setFont(new Font("Monospaced", Font.BOLD, 18));
        g.setColor(Color.WHITE);
        center(g, "Days worked: " + day + "    Units released: " + totalReleased + "    Score: " + score, W / 2, 470);
        g.setColor(new Color(0xFFCDD2));
        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        center(g, "Somewhere, a hammock sways gently in the breeze.", W / 2, 505);
        if (((int) (anim * 2)) % 2 == 0) {
            g.setFont(new Font("Monospaced", Font.BOLD, 20));
            g.setColor(new Color(0xFFD600));
            center(g, "Press ENTER to try again", W / 2, 550);
        }
    }

    // ================================================================ util
    static String fmtTime(double minutes) {
        int m = (int) minutes;
        return String.format("%02d:%02d", (m / 60) % 24, m % 60);
    }

    static void center(Graphics2D g, String s, int cx, int y) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(s, cx - fm.stringWidth(s) / 2, y);
    }
}
