package com.hastane.ui;

import com.hastane.db.DataAccessException;
import com.hastane.service.AuthorizationException;
import com.hastane.service.ValidationException;
import com.hastane.state.IllegalStateTransitionException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.Date;

/** Arayüz yardımcıları: hata/bilgi mesajları, tarih seçici, tablo ve buton biçimlendirme. */
public final class UiUtil {

    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    public static final Color PRIMARY = new Color(0, 105, 140);
    public static final Color DANGER = new Color(178, 34, 34);
    public static final Color SUCCESS = new Color(34, 120, 60);

    private UiUtil() {
    }

    @FunctionalInterface
    public interface Action {
        void run();
    }

    /**
     * Bir kullanıcı işlemini çalıştırır; iş kuralı/yetki hatalarını uygun mesajla gösterir.
     *
     * @return işlem başarılıysa true
     */
    public static boolean run(Component parent, Action action) {
        try {
            action.run();
            return true;
        } catch (ValidationException | IllegalStateTransitionException e) {
            JOptionPane.showMessageDialog(parent, e.getMessage(), "Uyarı", JOptionPane.WARNING_MESSAGE);
        } catch (AuthorizationException e) {
            JOptionPane.showMessageDialog(parent, e.getMessage(), "Yetkisiz İşlem", JOptionPane.ERROR_MESSAGE);
        } catch (DataAccessException e) {
            JOptionPane.showMessageDialog(parent, "Veritabanı hatası: " + e.getMessage(), "Hata", JOptionPane.ERROR_MESSAGE);
        } catch (RuntimeException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(parent, "Beklenmeyen hata: " + e, "Hata", JOptionPane.ERROR_MESSAGE);
        }
        return false;
    }

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Bilgi", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void warn(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Uyarı", JOptionPane.WARNING_MESSAGE);
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Onay", JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    // ---------------------------------------------------------------- tarih / saat

    public static JSpinner dateSpinner(LocalDate initial) {
        JSpinner s = new JSpinner(new SpinnerDateModel(toDate(initial), null, null, Calendar.DAY_OF_MONTH));
        s.setEditor(new JSpinner.DateEditor(s, "dd.MM.yyyy"));
        s.setPreferredSize(new Dimension(120, s.getPreferredSize().height));
        return s;
    }

    public static LocalDate getDate(JSpinner s) {
        return ((Date) s.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    public static void setDate(JSpinner s, LocalDate d) {
        s.setValue(toDate(d));
    }

    private static Date toDate(LocalDate d) {
        return Date.from(d.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    /** 06:00 - 23:00 arası 15 dakikalık saat seçimi. */
    public static JComboBox<LocalTime> timeCombo(LocalTime initial) {
        JComboBox<LocalTime> c = new JComboBox<>();
        for (LocalTime t = LocalTime.of(6, 0); !t.isAfter(LocalTime.of(23, 0)); t = t.plusMinutes(15)) {
            c.addItem(t);
        }
        c.setSelectedItem(initial);
        return c;
    }

    public static String format(LocalDate d) {
        return d == null ? "" : d.format(DATE);
    }

    // ---------------------------------------------------------------- bileşenler

    public static JButton button(String text, Color color) {
        JButton b = new JButton(text);
        if (color != null) {
            b.setForeground(color);
        }
        b.setFocusPainted(false);
        return b;
    }

    public static JLabel title(String text) {
        JLabel l = new JLabel(text);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 16f));
        l.setForeground(PRIMARY);
        l.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        return l;
    }

    public static JLabel hint(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(Color.GRAY);
        l.setHorizontalAlignment(SwingConstants.LEFT);
        return l;
    }

    public static JPanel row(JComponent... components) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        for (JComponent c : components) {
            p.add(c);
        }
        return p;
    }

    public static JScrollPane scroll(JTable table) {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        table.setAutoCreateRowSorter(true);
        table.getTableHeader().setReorderingAllowed(false);
        table.setFillsViewportHeight(true);
        return new JScrollPane(table);
    }

    /** Seçili satırı model indeksine çevirir (sıralama açıkken gerekli). */
    public static <T> T selected(JTable table, SimpleTableModel<T> model) {
        int view = table.getSelectedRow();
        return view < 0 ? null : model.getRow(table.convertRowIndexToModel(view));
    }

    public static Integer parseOptionalInt(String text, String field) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException(field + " sayı olmalıdır.");
        }
    }
}
