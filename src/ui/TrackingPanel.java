package ui;

import auth.Role;
import auth.User;
import facade.ShippingPlatformFacade;
import shipments.Shipment;
import shipments.ShipmentStatus;
import tracking.TrackingEvent;
import tracking.observer.CustomerNotification;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class TrackingPanel extends JPanel {
    private static final Color DEEP_NAVY = new Color(0x0F, 0x29, 0x4A);
    private static final Color NAVY_HOVER = new Color(0x18, 0x3B, 0x66);
    private static final Color SLATE_GRAY = new Color(0x47, 0x55, 0x69);
    private static final Color COOL_MIST = new Color(0xF8, 0xFA, 0xFC);
    private static final Color PURE_WHITE = Color.WHITE;
    private static final Color BORDER_LIGHT = new Color(0xE2, 0xE8, 0xF0);
    private static final Color BORDER_INPUT = new Color(0xCB, 0xD5, 0xE1);
    private static final Color ERROR_RED = new Color(0xDC, 0x26, 0x26);
    private static final Color SUCCESS_GREEN = new Color(0x15, 0x80, 0x3D);
    private static final Color WARNING_AMBER = new Color(0xB4, 0x53, 0x09);

    private final ShippingPlatformFacade facade;

    private final JTextField searchField = new JTextField();
    private final JComboBox<String> quickShipmentCombo = new JComboBox<>();
    private final JLabel feedbackLabel = new JLabel("Enter a Shipment ID or Tracking Number to view live status and timeline.");

    private final JLabel summaryIdLabel = new JLabel("No shipment selected");
    private final JLabel summaryRouteLabel = new JLabel("Select a shipment above or enter a tracking number.");
    private final JLabel statusBadgeLabel = new JLabel("--");

    private final DefaultTableModel timelineModel;
    private final JTable timelineTable;

    private final DefaultListModel<String> exceptionListModel = new DefaultListModel<>();
    private final JList<String> exceptionList = new JList<>(exceptionListModel);

    private final DefaultListModel<String> notificationListModel = new DefaultListModel<>();
    private final JList<String> notificationList = new JList<>(notificationListModel);

    private final JComboBox<ShipmentStatus> targetStatusCombo = new JComboBox<>(ShipmentStatus.values());
    private final JTextField updateLocationField = new JTextField("Cairo Distribution Hub");
    private final JTextField updateDescField = new JTextField();
    private final JCheckBox exceptionCheck = new JCheckBox("Exception / Delay");
    private JPanel staffUpdateCard;

    private String activeShipmentId;

    public TrackingPanel(ShippingPlatformFacade facade) {
        this.facade = facade;
        setLayout(new BorderLayout(0, 12));
        setBackground(COOL_MIST);
        setBorder(new EmptyBorder(18, 24, 18, 24));

        // --- Top Search & Summary Card ---
        JPanel topCard = createCardPanel(new BorderLayout(0, 10));

        JPanel searchRow = new JPanel(new BorderLayout(10, 0));
        searchRow.setOpaque(false);

        JLabel title = new JLabel("Shipment Tracking & Notifications");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        title.setForeground(DEEP_NAVY);

        JPanel searchControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        searchControls.setOpaque(false);

        searchField.setPreferredSize(new Dimension(170, 32));
        styleInput(searchField);
        searchField.setToolTipText("e.g. SHP-2001 or FED-2001DEMO");

        quickShipmentCombo.setPreferredSize(new Dimension(250, 32));
        quickShipmentCombo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        quickShipmentCombo.setBackground(PURE_WHITE);

        JButton trackBtn = createPrimaryButton("Track", 85, 32);
        JButton syncBtn = createSecondaryButton("Sync Courier", 115, 32);

        searchControls.add(new JLabel("Quick Pick:"));
        searchControls.add(quickShipmentCombo);
        searchControls.add(new JLabel("ID / Tracking:"));
        searchControls.add(searchField);
        searchControls.add(trackBtn);
        searchControls.add(syncBtn);

        searchRow.add(title, BorderLayout.WEST);
        searchRow.add(searchControls, BorderLayout.EAST);

        // Status summary strip
        JPanel summaryStrip = new JPanel(new BorderLayout(12, 0));
        summaryStrip.setBackground(COOL_MIST);
        summaryStrip.setBorder(new CompoundBorder(
                new LineBorder(BORDER_LIGHT, 1),
                new EmptyBorder(10, 14, 10, 14)
        ));

        JPanel summaryLeft = new JPanel(new GridLayout(2, 1, 0, 2));
        summaryLeft.setOpaque(false);
        summaryIdLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        summaryIdLabel.setForeground(DEEP_NAVY);
        summaryRouteLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        summaryRouteLabel.setForeground(SLATE_GRAY);
        summaryLeft.add(summaryIdLabel);
        summaryLeft.add(summaryRouteLabel);

        statusBadgeLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        statusBadgeLabel.setOpaque(true);
        statusBadgeLabel.setBackground(DEEP_NAVY);
        statusBadgeLabel.setForeground(PURE_WHITE);
        statusBadgeLabel.setBorder(new EmptyBorder(6, 14, 6, 14));

        summaryStrip.add(summaryLeft, BorderLayout.CENTER);
        summaryStrip.add(statusBadgeLabel, BorderLayout.EAST);

        feedbackLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        feedbackLabel.setForeground(SLATE_GRAY);

        topCard.add(searchRow, BorderLayout.NORTH);
        topCard.add(summaryStrip, BorderLayout.CENTER);
        topCard.add(feedbackLabel, BorderLayout.SOUTH);

        // --- Center Split: Timeline (Left) + Exceptions & Notifications (Right) ---
        JPanel centerSplit = new JPanel(new GridBagLayout());
        centerSplit.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weighty = 1.0;

        // Left: Chronological Tracking Timeline
        JPanel timelineCard = createCardPanel(new BorderLayout(0, 8));
        JLabel timelineTitle = new JLabel("Chronological Tracking Timeline");
        timelineTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        timelineTitle.setForeground(DEEP_NAVY);

        String[] cols = {"Timestamp", "Status", "Location", "Description", "Carrier Code", "Type"};
        timelineModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        timelineTable = new JTable(timelineModel);
        timelineTable.setRowHeight(26);
        timelineTable.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        timelineTable.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        timelineTable.getTableHeader().setBackground(COOL_MIST);
        timelineTable.getTableHeader().setForeground(DEEP_NAVY);
        timelineTable.setGridColor(BORDER_LIGHT);
        timelineTable.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setFont(new Font("Segoe UI", Font.BOLD, 11));
                if ("EXCEPTION".equals(value)) {
                    setForeground(ERROR_RED);
                } else {
                    setForeground(SUCCESS_GREEN);
                }
                return c;
            }
        });

        JScrollPane timelineScroll = new JScrollPane(timelineTable);
        timelineScroll.setBorder(new LineBorder(BORDER_LIGHT, 1));

        timelineCard.add(timelineTitle, BorderLayout.NORTH);
        timelineCard.add(timelineScroll, BorderLayout.CENTER);

        // Staff status update panel (State pattern)
        staffUpdateCard = buildStaffUpdateStrip();
        timelineCard.add(staffUpdateCard, BorderLayout.SOUTH);

        gbc.gridx = 0;
        gbc.weightx = 0.62;
        gbc.insets = new Insets(0, 0, 0, 12);
        centerSplit.add(timelineCard, gbc);

        // Right: Exceptions + Customer Notifications stacked
        JPanel rightColumn = new JPanel(new GridLayout(2, 1, 0, 12));
        rightColumn.setOpaque(false);

        JPanel exceptionsCard = createCardPanel(new BorderLayout(0, 8));
        JLabel excTitle = new JLabel("Delivery Exceptions");
        excTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        excTitle.setForeground(ERROR_RED);
        exceptionList.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        exceptionList.setForeground(ERROR_RED);
        JScrollPane excScroll = new JScrollPane(exceptionList);
        excScroll.setBorder(new LineBorder(BORDER_LIGHT, 1));
        exceptionsCard.add(excTitle, BorderLayout.NORTH);
        exceptionsCard.add(excScroll, BorderLayout.CENTER);

        JPanel notificationsCard = createCardPanel(new BorderLayout(0, 8));
        JLabel notifTitle = new JLabel("Customer Notifications (Observer)");
        notifTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        notifTitle.setForeground(DEEP_NAVY);
        notificationList.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        notificationList.setForeground(DEEP_NAVY);
        JScrollPane notifScroll = new JScrollPane(notificationList);
        notifScroll.setBorder(new LineBorder(BORDER_LIGHT, 1));
        notificationsCard.add(notifTitle, BorderLayout.NORTH);
        notificationsCard.add(notifScroll, BorderLayout.CENTER);

        rightColumn.add(exceptionsCard);
        rightColumn.add(notificationsCard);

        gbc.gridx = 1;
        gbc.weightx = 0.38;
        gbc.insets = new Insets(0, 0, 0, 0);
        centerSplit.add(rightColumn, gbc);

        add(topCard, BorderLayout.NORTH);
        add(centerSplit, BorderLayout.CENTER);

        // Wire Actions
        trackBtn.addActionListener(e -> loadShipment(searchField.getText().trim()));
        searchField.addActionListener(e -> loadShipment(searchField.getText().trim()));
        quickShipmentCombo.addActionListener(e -> {
            String selected = (String) quickShipmentCombo.getSelectedItem();
            if (selected != null && selected.contains(" | ")) {
                String id = selected.split(" \\| ")[0].trim();
                searchField.setText(id);
                loadShipment(id);
            }
        });
        syncBtn.addActionListener(e -> handleSyncCourier());

        refreshView();
    }

    private JPanel buildStaffUpdateStrip() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        panel.setBackground(COOL_MIST);
        panel.setBorder(new CompoundBorder(
                new LineBorder(BORDER_LIGHT, 1),
                new EmptyBorder(4, 6, 4, 6)
        ));

        JLabel lbl = new JLabel("Transition State:");
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lbl.setForeground(DEEP_NAVY);

        targetStatusCombo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        targetStatusCombo.setPreferredSize(new Dimension(135, 28));

        updateLocationField.setPreferredSize(new Dimension(125, 28));
        styleInput(updateLocationField);
        updateLocationField.setToolTipText("Location");

        updateDescField.setPreferredSize(new Dimension(150, 28));
        styleInput(updateDescField);
        updateDescField.setToolTipText("Event description (optional)");

        exceptionCheck.setOpaque(false);
        exceptionCheck.setFont(new Font("Segoe UI", Font.PLAIN, 11));

        JButton updateBtn = createPrimaryButton("Apply Status", 105, 28);
        updateBtn.addActionListener(e -> handleManualStatusTransition());

        panel.add(lbl);
        panel.add(targetStatusCombo);
        panel.add(updateLocationField);
        panel.add(updateDescField);
        panel.add(exceptionCheck);
        panel.add(updateBtn);
        return panel;
    }

    public void refreshView() {
        User currentUser = facade.getCurrentUser();
        boolean isStaff = currentUser != null && currentUser.getRole() != Role.CUSTOMER;
        staffUpdateCard.setVisible(isStaff);

        String previousSelection = activeShipmentId;
        quickShipmentCombo.removeAllItems();
        List<Shipment> shipments = facade.getAllTrackedShipments();
        for (Shipment s : shipments) {
            quickShipmentCombo.addItem(s.getShipmentId() + " | " + s.getTrackingNumber()
                    + " (" + s.getCourierName() + " - " + s.getStatus().getDisplayName() + ")");
        }

        if (previousSelection != null) {
            loadShipment(previousSelection);
        } else if (!shipments.isEmpty()) {
            Shipment first = shipments.stream()
                    .filter(s -> s.getShipmentId().equals("SHP-2001"))
                    .findFirst()
                    .orElse(shipments.get(0));
            searchField.setText(first.getShipmentId());
            loadShipment(first.getShipmentId());
        } else {
            refreshNotificationsOnly();
        }
    }

    private void loadShipment(String idOrTracking) {
        if (idOrTracking == null || idOrTracking.isBlank()) {
            setFeedback("Please enter a Shipment ID or Tracking Number.", ERROR_RED);
            return;
        }
        try {
            Shipment s = facade.trackShipment(idOrTracking);
            this.activeShipmentId = s.getShipmentId();

            String providerName = facade.getTrackingProviderName(s.getCourierName());
            summaryIdLabel.setText(s.getShipmentId() + "  •  Tracking: " + s.getTrackingNumber()
                    + "  •  " + s.getCourierName() + " (" + s.getServiceTier() + ")");
            summaryRouteLabel.setText("From: " + s.getSenderAddress().getCity()
                    + "  →  To: " + s.getRecipientAddress().getCity()
                    + "  |  Adapter: " + providerName
                    + "  |  Allowed Next: " + s.getAllowedNextStatuses());
            updateStatusBadge(s.getStatus());

            timelineModel.setRowCount(0);
            for (TrackingEvent evt : facade.getTrackingTimeline(s.getShipmentId())) {
                timelineModel.addRow(new Object[]{
                        evt.getFormattedTimestamp(),
                        evt.getStatus().getDisplayName(),
                        evt.getLocation(),
                        evt.getDescription(),
                        evt.getRawCarrierCode(),
                        evt.isExceptionEvent() ? "EXCEPTION" : "NORMAL"
                });
            }

            exceptionListModel.clear();
            List<TrackingEvent> exceptions = facade.getDeliveryExceptions(s.getShipmentId());
            if (exceptions.isEmpty()) {
                exceptionListModel.addElement("No delivery exceptions recorded for " + s.getShipmentId() + ".");
            } else {
                for (TrackingEvent ex : exceptions) {
                    exceptionListModel.addElement("[" + ex.getFormattedTimestamp() + "] "
                            + ex.getStatus().getDisplayName() + ": " + ex.getDescription());
                }
            }

            refreshNotificationsOnly();
            setFeedback("Loaded tracking timeline for " + s.getShipmentId() + ".", SUCCESS_GREEN);
        } catch (IllegalArgumentException ex) {
            setFeedback(ex.getMessage(), ERROR_RED);
        }
    }

    private void refreshNotificationsOnly() {
        notificationListModel.clear();
        List<CustomerNotification> notifications = facade.getCurrentUserNotifications();
        if (notifications.isEmpty()) {
            notificationListModel.addElement("No customer notifications yet.");
        } else {
            for (CustomerNotification n : notifications) {
                notificationListModel.addElement(n.toString());
            }
        }
    }

    private void handleSyncCourier() {
        if (activeShipmentId == null) {
            setFeedback("Track a shipment first before syncing with courier feed.", ERROR_RED);
            return;
        }
        try {
            List<TrackingEvent> added = facade.syncTrackingWithCourier(activeShipmentId);
            loadShipment(activeShipmentId);
            if (added.isEmpty()) {
                setFeedback("Courier feed checked: shipment " + activeShipmentId + " is already up to date.", SLATE_GRAY);
            } else {
                setFeedback("Imported " + added.size() + " new event(s) via courier adapter for " + activeShipmentId + ".", SUCCESS_GREEN);
            }
        } catch (RuntimeException ex) {
            setFeedback(ex.getMessage(), ERROR_RED);
        }
    }

    private void handleManualStatusTransition() {
        if (activeShipmentId == null) {
            setFeedback("Track a shipment first.", ERROR_RED);
            return;
        }
        ShipmentStatus target = (ShipmentStatus) targetStatusCombo.getSelectedItem();
        String location = updateLocationField.getText().trim();
        String desc = updateDescField.getText().trim();
        if (desc.isEmpty() && target != null) {
            desc = "Shipment updated to " + target.getDisplayName();
        }
        try {
            facade.updateShipmentStatus(activeShipmentId, target, location, desc, exceptionCheck.isSelected());
            updateDescField.setText("");
            exceptionCheck.setSelected(false);
            loadShipment(activeShipmentId);
            setFeedback("Transitioned " + activeShipmentId + " to " + target.getDisplayName() + " & notified observers.", SUCCESS_GREEN);
        } catch (RuntimeException ex) {
            setFeedback(ex.getMessage(), ERROR_RED);
        }
    }

    private void updateStatusBadge(ShipmentStatus status) {
        statusBadgeLabel.setText(status.getDisplayName().toUpperCase());
        switch (status) {
            case DELIVERED -> statusBadgeLabel.setBackground(SUCCESS_GREEN);
            case DELIVERY_FAILED, RETURNED -> statusBadgeLabel.setBackground(ERROR_RED);
            case IN_TRANSIT, OUT_FOR_DELIVERY -> statusBadgeLabel.setBackground(WARNING_AMBER);
            default -> statusBadgeLabel.setBackground(DEEP_NAVY);
        }
    }

    private void setFeedback(String msg, Color color) {
        feedbackLabel.setForeground(color);
        feedbackLabel.setText(msg);
    }

    private JPanel createCardPanel(LayoutManager layout) {
        JPanel card = new JPanel(layout);
        card.setBackground(PURE_WHITE);
        card.setBorder(new CompoundBorder(
                new LineBorder(BORDER_LIGHT, 1),
                new EmptyBorder(14, 16, 14, 16)
        ));
        return card;
    }

    private void styleInput(JTextField field) {
        field.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        field.setForeground(DEEP_NAVY);
        field.setBackground(PURE_WHITE);
        field.setBorder(new CompoundBorder(
                new LineBorder(BORDER_INPUT, 1),
                new EmptyBorder(4, 8, 4, 8)
        ));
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
        btn.setForeground(DEEP_NAVY);
        btn.setPreferredSize(new Dimension(width, height));
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }
}
