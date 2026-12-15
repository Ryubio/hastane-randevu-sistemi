package com.hastane.ui;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Nesne listesini sütun tanımlarıyla tabloya bağlayan genel, salt-okunur tablo modeli. */
public class SimpleTableModel<T> extends AbstractTableModel {

    public record Column<T>(String name, Function<T, Object> getter) {
    }

    private final List<Column<T>> columns = new ArrayList<>();
    private List<T> rows = new ArrayList<>();

    public SimpleTableModel<T> col(String name, Function<T, Object> getter) {
        columns.add(new Column<>(name, getter));
        return this;
    }

    public void setRows(List<T> rows) {
        this.rows = new ArrayList<>(rows);
        fireTableDataChanged();
    }

    public T getRow(int index) {
        return rows.get(index);
    }

    public List<T> getRows() {
        return rows;
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return columns.size();
    }

    @Override
    public String getColumnName(int column) {
        return columns.get(column).name();
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Object v = columns.get(columnIndex).getter().apply(rows.get(rowIndex));
        return v == null ? "" : v;
    }

    /**
     * Sütundaki tüm değerler aynı türdeyse o türü döndürür (sayılar sayı gibi sıralanır).
     * Sütunda karışık türler varsa (ör. 20 ve "varsayılan", ya da boş hücre için "") Object.class
     * döndürülür; böylece tablo sıralayıcı değerleri metin olarak karşılaştırır ve tür hatası oluşmaz.
     */
    @Override
    public Class<?> getColumnClass(int columnIndex) {
        Class<?> found = null;
        for (int r = 0; r < rows.size(); r++) {
            Class<?> c = getValueAt(r, columnIndex).getClass();
            if (found == null) {
                found = c;
            } else if (found != c) {
                return Object.class;
            }
        }
        return found == null ? Object.class : found;
    }
}
