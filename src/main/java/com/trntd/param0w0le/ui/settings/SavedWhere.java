package com.trntd.param0w0le.ui.settings;

import com.trntd.param0w0le.settings.FileState;
import com.trntd.param0w0le.settings.SettingsHome;
import com.trntd.param0w0le.settings.SettingsImport;
import com.trntd.param0w0le.ui.kit.FlatButton;
import com.trntd.param0w0le.ui.kit.LinkButton;
import com.trntd.param0w0le.ui.kit.Look;
import com.trntd.param0w0le.ui.kit.Palette;
import com.trntd.param0w0le.ui.kit.Stack;
import com.trntd.param0w0le.ui.kit.Tone;
import com.trntd.param0w0le.ui.kit.WrapText;
import com.trntd.param0w0le.util.Text;

import javax.swing.JLabel;
import javax.swing.JPanel;
import java.util.List;
import java.util.stream.Stream;

/**
 * Cai dat dang duoc luu o dau, va nhung viec can nguoi dung quyet dinh.
 * Binh thuong chi la mot dong chu, xem line(). Phan con lai chi hien khi co chuyen.
 */
final class SavedWhere extends Stack {

    private static final int LONGEST = 60;

    private final SettingsHome home;
    private final HomeActions act;
    private final JLabel where = Look.soft("");
    private final LinkButton save = new LinkButton("", this::pick);
    private final LinkButton stop = new LinkButton("Stop saving to the file", this::stop);
    private final JPanel line = Look.row(10, where, save, stop);
    private final WrapText bad = new WrapText("", Look.font(), Palette.now().bad());
    private final Notice file = new Notice(Tone.AMBER);
    private final Notice old = new Notice(Tone.BLUE);
    private FileState shown;
    private SettingsImport offered;

    SavedWhere(SettingsHome home, HomeActions act) {
        super(1_100);
        this.home = home;
        this.act = act;
        put(bad, 0);
        put(file, 8);
        put(old, 8);
        old.setVisible(false);
        refresh();
    }

    /** Dong chu ngan, dat tren thanh cong cu. */
    JPanel line() { return line; }

    private static FlatButton button(String text, Tone tone, Runnable action) { return new FlatButton(text, action).tone(tone); }

    private void pick() { then(act::saveToFile); }

    private void stop() { then(act::stopSavingToFile); }

    private void then(Runnable work) {
        work.run();
        refresh();
    }

    /** Goi moi nhip, chi dung lai khi co thay doi. */
    void refresh() {
        String problem = home.problem();
        bad.text(problem.isEmpty() ? "" : "Couldn't save in this project. " + problem);
        bad.setVisible(!problem.isEmpty());
        FileState now = home.file();
        if (now != shown) {
            shown = now;
            showFile(now);
        }
        SettingsImport left = home.old().offer();
        if (left == null ? offered != null : !left.equals(offered)) {
            offered = left;
            showOld(left);
        }
    }

    private void showFile(FileState f) {
        boolean linked = f.kind() != FileState.Kind.NONE;
        boolean both = f.kind() == FileState.Kind.READING || f.kind() == FileState.Kind.SAVED;
        String path = f.path().length() > LONGEST ? "..." + f.path().substring(f.path().length() - LONGEST) : f.path();
        where.setText(both ? "Saved in this Burp project and in " + path : linked ? "Saved in this Burp project" : "Saved in this Burp project only");
        where.setToolTipText("Other projects have their own settings. "
                + (linked ? "File: " + f.path() : "A temporary project forgets them when Burp closes, so save to a file as well if you want to keep them."));
        save.text(linked ? "Save to another file" : "Also save to a file");
        stop.setVisible(linked);
        FlatButton overwrite = button("Overwrite the file", Tone.RED, () -> then(act::overwriteFile));
        switch (f.kind()) {
            case DIFFERENT -> file.show("This file has other values", f.path() + "\nNothing is written to it until you choose. " + effect(f.found()),
                    lines(f.found()), button("Use the file's values", Tone.PLAIN, () -> then(act::useFile)), overwrite);
            case MISSING -> file.show("The settings file is gone", f.path() + "\nThe settings saved in this project are used.", List.of(),
                    button("Write the file again", Tone.PLAIN, () -> then(act::overwriteFile)));
            case BROKEN -> {
                String text = f.path() + "\nThis isn't a ParaM0w0le settings file, or it has a typing mistake. Nothing is written to it.";
                // file lon qua thi khong giu lai duoc noi dung de hoan tac, nen khong cho ghi de
                if (f.raw() == null) file.show("This file can't be used", text, List.of(), look()); else file.show("This file can't be used", text, List.of(), look(), overwrite);
            }
            case FAILED -> file.show("Settings aren't saved to the file", f.path() + "\n" + f.problem() + " They are still saved in this project.", List.of(), look());
            default -> { }
        }
        file.setVisible(switch (f.kind()) {
            case DIFFERENT, MISSING, BROKEN, FAILED -> true;
            default -> false;
        });
        line.revalidate();
        revalidate();
        repaint();
    }

    private FlatButton look() { return button("Try again", Tone.PLAIN, () -> then(act::tryAgain)); }

    private static String effect(SettingsImport in) { return in.changes().isEmpty() ? "Some of it can't be used:" : "If you use the file, this changes:"; }

    private static List<String> lines(SettingsImport in) {
        return Stream.concat(in.changes().stream(), in.skipped().stream().map(s -> in.changes().isEmpty() ? s : "Can't be used: " + s)).toList();
    }

    private void showOld(SettingsImport in) {
        old.setVisible(in != null);
        if (in != null) {
            old.show("The previous version left " + Text.plural(in.changes().size(), "changed setting"),
                    "They were shared by every project. They aren't used here unless you want them. Using them changes this:", in.changes(),
                    button("Use them in this project", Tone.PLAIN, () -> then(act::useOld)), button("Delete them", Tone.RED, () -> then(act::deleteOld)));
        }
        revalidate();
        repaint();
    }
}
