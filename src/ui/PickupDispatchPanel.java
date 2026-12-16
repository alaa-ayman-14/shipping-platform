package ui;

import dispatch.PickupRequest;
import dispatch.PickupStatus;
import facade.ShippingPlatformFacade;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class PickupDispatchPanel extends JPanel {
    // Matching Cartage Trust & Precision Palette
    private static final Color DEEP_NAVY = new Color(0x0F, 0x29, 0x4A);
    private static final Color NAVY_HOVER = new Color(0x18, 0x3B, 0x66);
    private static final Color ELECTRIC_CYAN = new Color(0x00, 0xA8, 0xE8);
    private static final Color SLATE_GRAY = new Color(0x47, 0x55, 0x69);
    private static final Color COOL_MIST = new Color(0xF8, 0xFA, 0xFC);
    private static final Color PURE_WHITE = Color.WHITE;
    private static final Color BORDER_LIGHT = new Color(0xE2, 0xE8, 0xF0);
    private static final Color BORDER_INPUT = new Color(0xCB, 0xD5, 0xE1);
    private static final Color ERROR_RED = new Color(0xDC, 0x26, 0x26);
    private static final Color SUCCESS_GREEN = new Color(0x15, 0x80, 0x3D);
    private static final Color WARNING_AMBER = new Color(0xB4, 0x53, 0x09);

    private final ShippingPlatformFacade facade;

    private final DefaultTableModel tableModel;
    private final JTable pickupTable;
    private final JTextField rescheduleSlotField;
    private final JLabel feedbackLabel;
    private final JButton undoBtn;
    private final JTextArea auditLogArea;

    public PickupDispatchPanel(ShippingPlatformFacade facade) {
        this.facade = facade;
        setLayout(new BorderLayout(0, 14));
        setBackground(COOL_MIST);
        setBorder(new EmptyBorder(18, 24, 18, 24));

        // --- Top Card: Pickup Queue + Action Controls ---
        JPanel queueCard = new JPanel(new BorderLayout(0, 12));
        queueCard.setBackground(PURE_WHITE);
        queueCard.setBorder(new CompoundBorder(
                new LineBorder(BORDER_LIGHT, 1),
                new EmptyBorder(16, 20, 16, 20)
        ));

        // Header row
        JPanel headerRow = new JPanel(new BorderLayout());
        headerRow.setOpaque(false);

        JLabel title = new JLabel("Pickup & Dispatch Operations");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        title.setForeground(DEEP_NAVY);

        feedbackLabel = new JLabel("Select a pickup request to confirm, reschedule, or cancel.");
        feedbackLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        feedbackLabel.setForeground(SLATE_GRAY);

        headerRow.add(title, BorderLayout.WEST);
        headerRow.add(feedbackLabel, BorderLayout.EAST);

        // Table
        String[] columns = {"Pickup ID", "Shipment ID", "City", "Street", "Weight (kg)", "Scheduled Slot", "Status"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        pickupTable = new JTable(tableModel);
        pickupTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        pickupTable.setRowHeight(28);
        pickupTable.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        pickupTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        pickupTable.getTableHeader().setBackground(COOL_MIST);
        pickupTable.getTableHeader().setForeground(DEEP_NAVY);
        pickupTable.setGridColor(BORDER_LIGHT);
        pickupTable.setSelectionBackground(new Color(0xE0, 0xF2, 0xFE));
        pickupTable.setSelectionForeground(DEEP_NAVY);

        // Color-coded status renderer
        pickupTable.getColumnModel().getColumn(6).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setFont(new Font("Segoe UI", Font.BOLD, 11));
                if (value instanceof PickupStatus status) {
                    switch (status) {
                        case CONFIRMED -> setForeground(SUCCESS_GREEN);
                        case RESCHEDULED -> setForeground(WARNING_AMBER);
                        case CANCELLED -> setForeground(ERROR_RED);
                        default -> setForeground(DEEP_NAVY);
                    }
                }
                return c;
            }
        });

        JScrollPane tableScroll = new JScrollPane(pickupTable);
        tableScroll.setBorder(new LineBorder(BORDER_LIGHT, 1));
        tableScroll.setPreferredSize(new Dimension(0, 185));

        // Action Controls Bar
        JPanel controlsBar = new JPanel(new BorderLayout(10, 0));
        controlsBar.setOpaque(false);

        JPanel leftActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftActions.setOpaque(false);

        JButton confirmBtn = createPrimaryButton("Confirm Pickup", 130, 34);
        JButton cancelBtn = createSecondaryButton("Cancel Pickup", 120, 34);

        JLabel slotLabel = new JLabel("New Slot:");
        slotLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        slotLabel.setForeground(DEEP_NAVY);

        rescheduleSlotField = new JTextField("2026-12-21 10:30", 14);
        rescheduleSlotField.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        rescheduleSlotField.setPreferredSize(new Dimension(145, 34));
        rescheduleSlotField.setBorder(new CompoundBorder(
                new LineBorder(BORDER_INPUT, 1),
                new EmptyBorder(4, 8, 4, 8)
        ));

        JButton rescheduleBtn = createSecondaryButton("Reschedule", 105, 34);

        leftActions.add(confirmBtn);
        leftActions.add(slotLabel);
        leftActions.add(rescheduleSlotField);
        leftActions.add(rescheduleBtn);
        leftActions.add(cancelBtn);

        undoBtn = createSecondaryButton("Undo Last Action", 135, 34);

        controlsBar.add(leftActions, BorderLayout.WEST);
        controlsBar.add(undoBtn, BorderLayout.EAST);

        queueCard.add(headerRow, BorderLayout.NORTH);
        queueCard.add(tableScroll, BorderLayout.CENTER);
        queueCard.add(controlsBar, BorderLayout.SOUTH);

        // --- Bottom Card: Command / Audit History ---
        JPanel auditCard = new JPanel(new BorderLayout(0, 8));
        auditCard.setBackground(PURE_WHITE);
        auditCard.setBorder(new CompoundBorder(
                new LineBorder(BORDER_LIGHT, 1),
                new EmptyBorder(14, 20, 14, 20)
        ));

        JLabel auditTitle = new JLabel("Command & Audit History");
        auditTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        auditTitle.setForeground(DEEP_NAVY);

        auditLogArea = new JTextArea(6, 40);
        auditLogArea.setEditable(false);
        auditLogArea.setFont(new Font("Consolas", Font.PLAIN, 12));
        auditLogArea.setBackground(COOL_MIST);
        auditLogArea.setForeground(DEEP_NAVY);
        auditLogArea.setBorder(new EmptyBorder(8, 10, 8, 10));

        JScrollPane auditScroll = new JScrollPane(auditLogArea);
        auditScroll.setBorder(new LineBorder(BORDER_LIGHT, 1));

        auditCard.add(auditTitle, BorderLayout.NORTH);
        auditCard.add(auditScroll, BorderLayout.CENTER);

        add(queueCard, BorderLayout.CENTER);
        add(auditCard, BorderLayout.SOUTH);

        // --- Wire Button Listeners ---
        confirmBtn.addActionListener(e -> handleConfirm());
        rescheduleBtn.addActionListener(e -> handleReschedule());
        cancelBtn.addActionListener(e -> handleCancel());
        undoBtn.addActionListener(e -> handleUndo());

        refreshView();
    }

    private String getSelectedPickupId() {
        int row = pickupTable.getSelectedRow();
        if (row < 0) {
            setFeedback("Please select a pickup row from the table first.", ERROR_RED);
            return null;
        }
        return (String) tableModel.getValueAt(row, 0);
    }

    private void handleConfirm() {
        String pickupId = getSelectedPickupId();
        if (pickupId == null) return;
        try {
            String msg = facade.confirmPickup(pickupId);
            setFeedback(msg, SUCCESS_GREEN);
            refreshView();
        } catch (RuntimeException ex) {
            setFeedback(ex.getMessage(), ERROR_RED);
        }
    }

    private void handleReschedule() {
        String pickupId = getSelectedPickupId();
        if (pickupId == null) return;
        String newSlot = rescheduleSlotField.getText().trim();
        try {
            String msg = facade.reschedulePickup(pickupId, newSlot);
            setFeedback(msg, SUCCESS_GREEN);
            refreshView();
        } catch (RuntimeException ex) {
            setFeedback(ex.getMessage(), ERROR_RED);
        }
    }

    private void handleCancel() {
        String pickupId = getSelectedPickupId();
        if (pickupId == null) return;
        try {
            String msg = facade.cancelPickup(pickupId);
            setFeedback(msg, SUCCESS_GREEN);
            refreshView();
        } catch (RuntimeException ex) {
            setFeedback(ex.getMessage(), ERROR_RED);
        }
    }

    private void handleUndo() {
        try {
            String msg = facade.undoLastDispatchAction();
            setFeedback(msg, SUCCESS_GREEN);
            refreshView();
        } catch (RuntimeException ex) {
            setFeedback(ex.getMessage(), ERROR_RED);
        }
    }

    public void refreshView() {
        int selectedRow = pickupTable.getSelectedRow();
        tableModel.setRowCount(0);

        for (PickupRequest p : facade.getAllPickups()) {
            String city = (p.getOriginAddress() != null) ? p.getOriginAddress().getCity() : "-";
            String street = (p.getOriginAddress() != null) ? p.getOriginAddress().getStreet() : "-";
            tableModel.addRow(new Object[]{
                    p.getPickupId(),
                    p.getShipmentId(),
                    city,
                    street,
                    p.getTotalWeightKg(),
                    p.getScheduledSlot(),
                    p.getStatus()
            });
        }

        if (selectedRow >= 0 && selectedRow < tableModel.getRowCount()) {
            pickupTable.setRowSelectionInterval(selectedRow, selectedRow);
        }

        List<String> logs = facade.getDispatchAuditLog();
        if (logs.isEmpty()) {
            auditLogArea.setText("No dispatch commands executed yet.");
        } else {
            auditLogArea.setText(String.join("\n", logs));
            auditLogArea.setCaretPosition(auditLogArea.getDocument().getLength());
        }

        undoBtn.setEnabled(facade.canUndoDispatchAction());
    }

    private void setFeedback(String message, Color color) {
        feedbackLabel.setForeground(color);
        feedbackLabel.setText(message);
    }

    private JButton createPrimaryButton(String text, int width, int height) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = getModel().isPressed() ? new Color(0x09, 0x1B, 0x32)
                        : getModel().isRollover() ? NAVY_HOVER
                        : DEEP_NAVY;
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setForeground(PURE_WHITE);
        btn.setPreferredSize(new Dimension(width, height));
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private JButton createSecondaryButton(String text, int width, int height) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? COOL_MIST : PURE_WHITE);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 6, 6);
                g2.setColor(BORDER_INPUT);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 6, 6);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setForeground(isEnabled() ? DEEP_NAVY : SLATE_GRAY);
        btn.setPreferredSize(new Dimension(width, height));
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }
}