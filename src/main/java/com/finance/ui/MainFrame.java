package com.finance.ui;

import com.finance.dto.TransactionFilter;
import com.finance.dto.TransactionSort;
import com.finance.dto.UserSession;
import com.finance.exception.AppException;
import com.finance.exception.ValidationException;
import com.finance.model.Category;
import com.finance.model.Transaction;
import com.finance.model.TransactionStatus;
import com.finance.model.TransactionType;

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

public class MainFrame extends JFrame {

    private static final int PAGE_SIZE = 20;

    private boolean adjusting; // true, пока мы сами меняем элементы фильтров программно

    private final transient UserSession session;
    private final transient AppServices services;

    private final TransactionTableModel tableModel = new TransactionTableModel();
    private final JTable table = new JTable(tableModel);

    private final JTextField fromField = new JTextField(9);
    private final JTextField toField = new JTextField(9);
    private final JTextField keywordField = new JTextField(14);
    private final JComboBox<Option<Long>> categoryBox = new JComboBox<>();
    private final JComboBox<Option<TransactionType>> typeBox = new JComboBox<>();
    private final JComboBox<Option<TransactionStatus>> statusBox = new JComboBox<>();
    private final JComboBox<Option<TransactionSort>> sortBox = new JComboBox<>();

    private final JButton prevButton = new JButton("< Prev");
    private final JButton nextButton = new JButton("Next >");
    private final JLabel pageLabel = new JLabel();

    private int page;

    public MainFrame(UserSession session, AppServices services) {
        super("Finance Tracker - " + session.username() + " (" + session.role() + ")");
        this.session = session;
        this.services = services;
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        fillStaticOptions();
        reloadCategories();

        add(buildFilterPanel(), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(buildPagingPanel(), BorderLayout.SOUTH);

        table.setRowHeight(24);
        table.setFillsViewportHeight(true);
        setPreferredSize(new Dimension(1000, 600));
        pack();
        setLocationRelativeTo(null);

        search(0);
    }

    private void fillStaticOptions() {
        typeBox.addItem(new Option<>("All types", null));
        for (TransactionType type : TransactionType.values()) {
            typeBox.addItem(new Option<>(type.name(), type));
        }
        statusBox.addItem(new Option<>("All statuses", null));
        for (TransactionStatus status : TransactionStatus.values()) {
            statusBox.addItem(new Option<>(status.name(), status));
        }
        sortBox.addItem(new Option<>("Date, newest first", TransactionSort.DATE_DESC));
        sortBox.addItem(new Option<>("Date, oldest first", TransactionSort.DATE_ASC));
        sortBox.addItem(new Option<>("Amount, high to low", TransactionSort.AMOUNT_DESC));
        sortBox.addItem(new Option<>("Amount, low to high", TransactionSort.AMOUNT_ASC));
    }

    /** Перечитывает категории пользователя: для выпадающего списка и для подписей в таблице. */
    private void reloadCategories() {
        List<Category> categories = services.categories().list(session);
        adjusting = true;
        try {
            categoryBox.removeAllItems();
            categoryBox.addItem(new Option<>("All categories", null));
            for (Category category : categories) {
                categoryBox.addItem(new Option<>(category.name() + " (" + category.type() + ")", category.id()));
            }
        } finally {
            adjusting = false;
        }
        tableModel.setCategories(categories);
    }

    private JPanel buildFilterPanel() {
        fromField.setToolTipText("yyyy-MM-dd");
        toField.setToolTipText("yyyy-MM-dd");

        JButton searchButton = new JButton("Search");
        JButton resetButton = new JButton("Reset");
        searchButton.addActionListener(e -> search(0));
        resetButton.addActionListener(e -> resetFilters());
        keywordField.addActionListener(e -> search(0));

        fromField.addActionListener(e -> search(0));
        toField.addActionListener(e -> search(0));
        categoryBox.addActionListener(e -> onFilterChanged());
        typeBox.addActionListener(e -> onFilterChanged());
        statusBox.addActionListener(e -> onFilterChanged());
        sortBox.addActionListener(e -> onFilterChanged());

        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        row1.add(new JLabel("From:"));
        row1.add(fromField);
        row1.add(new JLabel("To:"));
        row1.add(toField);
        row1.add(new JLabel("Category:"));
        row1.add(categoryBox);
        row1.add(new JLabel("Type:"));
        row1.add(typeBox);

        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        row2.add(new JLabel("Status:"));
        row2.add(statusBox);
        row2.add(new JLabel("Description:"));
        row2.add(keywordField);
        row2.add(new JLabel("Sort:"));
        row2.add(sortBox);
        row2.add(searchButton);
        row2.add(resetButton);

        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.add(row1);
        panel.add(row2);
        return panel;
    }

    private JPanel buildPagingPanel() {
        prevButton.addActionListener(e -> search(page - 1));
        nextButton.addActionListener(e -> search(page + 1));
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        panel.add(prevButton);
        panel.add(pageLabel);
        panel.add(nextButton);
        return panel;
    }

    private void resetFilters() {
        adjusting = true;
        try {
            fromField.setText("");
            toField.setText("");
            keywordField.setText("");
            categoryBox.setSelectedIndex(0);
            typeBox.setSelectedIndex(0);
            statusBox.setSelectedIndex(0);
            sortBox.setSelectedIndex(0);
        } finally {
            adjusting = false;
        }
        search(0);
    }

    /** Загружает страницу pageIndex. Запрашиваем на одну строку больше, чтобы узнать, есть ли следующая страница. */
    private void search(int pageIndex) {
        try {
            TransactionFilter filter = buildFilter(pageIndex);
            List<Transaction> rows = services.transactions().search(session, filter);
            boolean hasNext = rows.size() > PAGE_SIZE;
            tableModel.setRows(hasNext ? rows.subList(0, PAGE_SIZE) : rows);
            page = pageIndex;
            pageLabel.setText("Page " + (page + 1));
            prevButton.setEnabled(page > 0);
            nextButton.setEnabled(hasNext);
        } catch (AppException e) {
            ErrorHandler.show(this, e);
        }
    }

    private TransactionFilter buildFilter(int pageIndex) {
        return new TransactionFilter(
                session.id(),
                parseDate(fromField.getText(), "From date"),
                parseDate(toField.getText(), "To date"),
                selected(categoryBox),
                selected(typeBox),
                selected(statusBox),
                keywordField.getText(),
                selected(sortBox),
                PAGE_SIZE + 1,
                pageIndex * PAGE_SIZE);
    }

    private static <T> T selected(JComboBox<Option<T>> box) {
        return box.getItemAt(box.getSelectedIndex()).value();
    }

    private LocalDate parseDate(String text, String fieldName) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException e) {
            throw new ValidationException(fieldName + " must be in format yyyy-MM-dd");
        }
    }

    private void onFilterChanged() {
        if (!adjusting) {
            search(0);
        }
    }
}