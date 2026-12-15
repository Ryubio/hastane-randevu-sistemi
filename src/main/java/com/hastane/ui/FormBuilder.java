package com.hastane.ui;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/** "Etiket : alan" satırlarından oluşan form paneli. */
public class FormBuilder {

    private final JPanel panel = new JPanel(new GridBagLayout());
    private int row = 0;

    public FormBuilder add(String label, JComponent field) {
        GridBagConstraints l = new GridBagConstraints();
        l.gridx = 0;
        l.gridy = row;
        l.anchor = GridBagConstraints.WEST;
        l.insets = new Insets(4, 4, 4, 10);
        panel.add(new JLabel(label), l);

        GridBagConstraints f = new GridBagConstraints();
        f.gridx = 1;
        f.gridy = row++;
        f.fill = GridBagConstraints.HORIZONTAL;
        f.weightx = 1;
        f.insets = new Insets(4, 4, 4, 4);
        panel.add(field, f);
        return this;
    }

    public JPanel build() {
        return panel;
    }
}
