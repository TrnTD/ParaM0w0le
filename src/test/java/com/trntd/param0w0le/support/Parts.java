package com.trntd.param0w0le.support;

import javax.swing.AbstractButton;
import javax.swing.JComponent;
import java.awt.Component;
import java.awt.Container;
import java.awt.event.ActionEvent;
import java.util.function.Predicate;

/** Tim thanh phan trong man hinh va bam phim, de test giao dien khong can mo cua so. */
public final class Parts {

    private Parts() { }

    public static <T extends Component> T find(Container in, Class<T> type, Predicate<T> ok) {
        for (Component c : in.getComponents()) {
            if (type.isInstance(c) && ok.test(type.cast(c))) return type.cast(c);
            T t = c instanceof Container k ? find(k, type, ok) : null;
            if (t != null) return t;
        }
        return null;
    }

    public static AbstractButton button(Container in, String text) { return find(in, AbstractButton.class, b -> text.equals(b.getText())); }

    /** key viet nhu trong RowMenu, vi du "control R". */
    public static void key(JComponent on, String key) {
        on.getActionMap().get("row " + key).actionPerformed(new ActionEvent(on, ActionEvent.ACTION_PERFORMED, key));
    }
}
