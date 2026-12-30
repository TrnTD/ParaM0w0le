package com.trntd.param0w0le.ui.log.rows;

/** Bang ma moi dong co mot so rieng, nho vay tim lai duoc dong cu sau khi noi dung doi. */
public interface Placed {

    /** So cua dong nay, tinh theo thu tu trong bang chua sap xep. */
    int idAt(int row);

    /** Vi tri trong bang chua sap xep, am neu khong co. */
    int indexOf(int id);
}
