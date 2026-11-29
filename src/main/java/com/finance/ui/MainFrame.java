package com.finance.ui;

import com.finance.dto.UserSession;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import java.awt.Dimension;

public class MainFrame extends JFrame {

    public MainFrame(UserSession session, AppServices services) {
        super("Finance Tracker");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        add(new JLabel("Welcome, " + session.username() + " (" + session.role() + ")",
                SwingConstants.CENTER));
        setPreferredSize(new Dimension(900, 600));
        pack();
        setLocationRelativeTo(null);
    }
}
