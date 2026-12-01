import java.util.*;
import java.util.function.IntConsumer;

/** A Pokémon-style text box: one or more pages, optionally ending in a choice menu. */
class Dialog {
    final List<String> pages = new ArrayList<>();
    String[] options;          // shown after the last page, or null
    int cancelIndex = -1;      // option chosen by the X / Esc key
    IntConsumer onChoose;      // called with the chosen option index
    Runnable onDone;           // called when a plain dialog is dismissed
    boolean alert;             // red-tinted box (strikes)

    int page = 0;
    double shown = 0;
    int sel = 0;

    Dialog(String... texts) { pages.addAll(Arrays.asList(texts)); }

    String current() { return pages.get(page); }
    boolean pageDone() { return shown >= current().length(); }
    boolean lastPage() { return page >= pages.size() - 1; }
    boolean showingOptions() { return options != null && lastPage() && pageDone(); }
}
