package com.trntd.param0w0le.ui.apis;

import javax.accessibility.AccessibleContext;
import javax.accessibility.AccessibleRole;
import javax.swing.JComponent;

/** Dong tu ve. JComponent tron khong co phan cho trinh doc man hinh nen phai tu them. */
abstract class PaintedRow extends JComponent {

    @Override
    public AccessibleContext getAccessibleContext() {
        if (accessibleContext == null) {
            accessibleContext = new AccessibleJComponent() {
                @Override
                public AccessibleRole getAccessibleRole() { return AccessibleRole.LABEL; }
            };
        }
        return accessibleContext;
    }
}
