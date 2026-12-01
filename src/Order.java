import java.util.*;

/** A transfusion request for one unit of red cells. */
public class Order {
    static final String[] ANTIGENS = {"K", "E", "Fya", "c"};
    static final double[] AG_FREQ = {0.09, 0.30, 0.66, 0.80};
    static final String[] TYPE_OPTIONS = {"O POS", "O NEG", "A POS", "A NEG", "B POS", "B NEG", "AB POS", "AB NEG"};

    static final String[] FIRST = {"JANE", "JOHN", "MARIA", "DEV", "LUCY", "OMAR", "GRACE", "HANK", "ROSA", "WEI",
            "TOMMY", "ANNA", "LEON", "PRIYA", "FRED", "NORA", "CARL", "IVY", "SAM", "BEA", "EARL", "DORIS", "WALT", "RUTH"};
    static final String[] LAST = {"SMITH", "GARCIA", "NGUYEN", "PATEL", "JOHNSON", "KOWALSKI", "BROWN", "OKAFOR",
            "MILLER", "LOPEZ", "CHEN", "MURPHY", "DAVIS", "KIM", "RIVERA", "HOLT", "BAKER", "STONE", "PRICE", "WOODS"};
    static final String[] REASON = {"GI bleed", "Hip surgery", "Trauma bay 2", "Anemia, Hgb 6.8", "Post-op bleed",
            "Post-op, Hgb 7.0", "Oncology clinic", "Cardiac surgery", "Dialysis unit", "ICU bed 4"};

    static String agName(String a) { return a.equals("Fya") ? "Fy(a)" : a; }

    int id;
    String first, last, name, mrn, dob, reason, priority;
    String abo;
    boolean rh;
    String antibody;          // null when the antibody screen is truly negative
    double created, deadline; // game minutes

    String specName, specMrn, specDob;
    boolean mismatch;
    double recollectAt = -1;

    /** 0 verify, 1 type & screen, 2 pick unit, 3 crossmatch, 4 label & release */
    int stage = 0;
    String interpType;
    String knownAb;
    boolean screenCalled;
    List<Unit> stock;
    Unit unit;
    String xmIS, xmAHG;

    int[] fwd = new int[3]; // anti-A, anti-B, anti-D
    int[] rev = new int[2]; // A1 cells, B cells
    int sc1, sc2;

    Order(int id, double now, int day, Random r) {
        this.id = id;
        first = FIRST[r.nextInt(FIRST.length)];
        last = LAST[r.nextInt(LAST.length)];
        name = last + ", " + first;
        mrn = String.valueOf(100000 + r.nextInt(900000));
        dob = String.format("%02d/%02d/%04d", 1 + r.nextInt(12), 1 + r.nextInt(28), 1938 + r.nextInt(60));
        reason = REASON[r.nextInt(REASON.length)];

        // Blood type (AB nudged up a little so it shows up in play)
        double t = r.nextDouble();
        if (t < 0.36) { abo = "O"; rh = true; }
        else if (t < 0.43) { abo = "O"; rh = false; }
        else if (t < 0.73) { abo = "A"; rh = true; }
        else if (t < 0.79) { abo = "A"; rh = false; }
        else if (t < 0.88) { abo = "B"; rh = true; }
        else if (t < 0.91) { abo = "B"; rh = false; }
        else if (t < 0.97) { abo = "AB"; rh = true; }
        else { abo = "AB"; rh = false; }

        double abChance = Math.min(0.35, 0.14 + 0.04 * day);
        if (r.nextDouble() < abChance) antibody = ANTIGENS[r.nextInt(2) == 0 ? 0 : r.nextInt(ANTIGENS.length)];

        double statChance = Math.min(0.40, 0.08 + 0.06 * day);
        double p = r.nextDouble();
        if (p < statChance) priority = "STAT";
        else if (p < statChance + 0.35) priority = "ASAP";
        else priority = "ROUTINE";
        int window = priority.equals("STAT") ? 55 : priority.equals("ASAP") ? 80 : 110;
        created = now;
        deadline = now + window;

        // Bench results
        fwd[0] = abo.contains("A") ? 3 + r.nextInt(2) : 0;
        fwd[1] = abo.contains("B") ? 3 + r.nextInt(2) : 0;
        fwd[2] = rh ? 2 + r.nextInt(2) : 0;
        rev[0] = (abo.equals("O") || abo.equals("B")) ? 2 + r.nextInt(3) : 0;
        rev[1] = (abo.equals("O") || abo.equals("A")) ? 2 + r.nextInt(3) : 0;
        if (antibody != null) {
            sc1 = 1 + r.nextInt(3);
            sc2 = r.nextBoolean() ? 1 + r.nextInt(3) : 0;
            if (r.nextBoolean()) { int s = sc1; sc1 = sc2; sc2 = s; }
        }

        // Specimen tube label (sometimes mislabeled!)
        specName = name; specMrn = mrn; specDob = dob;
        double misChance = Math.min(0.30, 0.18 + 0.02 * day);
        if (r.nextDouble() < misChance) {
            mismatch = true;
            switch (r.nextInt(3)) {
                case 0: {
                    char[] c = mrn.toCharArray();
                    int i = 1 + r.nextInt(c.length - 1);
                    char n;
                    do { n = (char) ('0' + r.nextInt(10)); } while (n == c[i]);
                    c[i] = n;
                    specMrn = new String(c);
                    break;
                }
                case 1: {
                    String f2 = swapLetters(first, r);
                    if (f2.equals(first)) {
                        do { f2 = FIRST[r.nextInt(FIRST.length)]; } while (f2.equals(first));
                    }
                    specName = last + ", " + f2;
                    break;
                }
                default: {
                    int day0 = Integer.parseInt(dob.substring(3, 5));
                    int nd = day0 <= 27 ? day0 + 1 : day0 - 1;
                    specDob = dob.substring(0, 3) + String.format("%02d", nd) + dob.substring(5);
                }
            }
        }
    }

    private static String swapLetters(String s, Random r) {
        if (s.length() < 3) return s;
        int i = 1 + r.nextInt(s.length() - 2);
        char[] c = s.toCharArray();
        char tmp = c[i]; c[i] = c[i + 1]; c[i + 1] = tmp;
        return new String(c);
    }

    String trueType() { return abo + (rh ? " POS" : " NEG"); }

    static String rx(int n) { return n == 0 ? "0 " : n + "+"; }

    static boolean aboCompatible(String unitAbo, String patAbo) {
        if (unitAbo.equals("O")) return true;
        if (patAbo.equals("AB")) return true;
        return unitAbo.equals(patAbo);
    }

    boolean aboOk(Unit u) { return aboCompatible(u.abo, abo); }
    boolean rhOk(Unit u) { return rh || !u.rh; }
    boolean agOk(Unit u) { return antibody == null || !u.antigens.contains(antibody); }
    boolean safe(Unit u) { return aboOk(u) && rhOk(u) && agOk(u); }

    private static int unitSerial = 1000;

    static Unit makeUnit(String abo, boolean rh, String forceNeg, String forcePos, Random r) {
        Unit u = new Unit();
        u.id = "W" + (unitSerial++ % 9000 + 1000);
        u.abo = abo;
        u.rh = rh;
        for (int i = 0; i < ANTIGENS.length; i++) {
            if (r.nextDouble() < AG_FREQ[i]) u.antigens.add(ANTIGENS[i]);
        }
        if (forceNeg != null) u.antigens.remove(forceNeg);
        if (forcePos != null) u.antigens.add(forcePos);
        return u;
    }

    List<Unit> makeStock(Random r) {
        List<Unit> list = new ArrayList<>();
        // one guaranteed-safe, type-specific, antigen-negative unit
        list.add(makeUnit(abo, rh, antibody, null, r));
        // tempting distractors
        if (antibody != null) list.add(makeUnit(abo, rh, null, antibody, r));
        list.add(makeUnit(abo, !rh, null, null, r));
        String[] abos = {"O", "A", "B", "AB"};
        while (list.size() < 6) {
            list.add(makeUnit(abos[r.nextInt(4)], r.nextDouble() < 0.7, null, null, r));
        }
        Collections.shuffle(list, r);
        return list;
    }

    String stageName() {
        switch (stage) {
            case 0: return recollectAt >= 0 ? "Awaiting recollect" : "Verify order";
            case 1: return "Type & screen";
            case 2: return "Pick unit";
            case 3: return "Crossmatch";
            default: return "Label & release";
        }
    }
}
