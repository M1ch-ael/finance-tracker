package com.finance.ui;

import com.finance.model.Category;
import com.finance.model.Transaction;

import javax.swing.table.AbstractTableModel;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TransactionTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {"Date", "Category", "Type", "Description", "Amount", "Status"};

    private List<Transaction> rows = new ArrayList<>();
    private Map<Long, Category> categories = new HashMap<>();

    public void setRows(List<Transaction> rows) {
        this.rows = new ArrayList<>(rows);
        fireTableDataChanged();
    }

    public void setCategories(List<Category> list) {
        Map<Long, Category> map = new HashMap<>();
        for (Category category : list) {
            map.put(category.id(), category);
        }
        this.categories = map;
        fireTableDataChanged();
    }

    public Transaction getAt(int row) {
        return rows.get(row);
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Class<?> getColumnClass(int column) {
        return column == 4 ? BigDecimal.class : String.class;
    }

    @Override
    public Object getValueAt(int row, int column) {
        Transaction t = rows.get(row);
        Category category = categories.get(t.categoryId());
        return switch (column) {
            case 0 -> t.date().toString();
            case 1 -> category != null ? category.name() : "#" + t.categoryId();
            case 2 -> category != null ? category.type().name() : "";
            case 3 -> t.description();
            case 4 -> t.amount();
            case 5 -> t.status().name();
            default -> "";
        };
    }
}