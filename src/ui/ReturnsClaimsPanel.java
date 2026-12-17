package ui;

import facade.ShippingPlatformFacade;
import returns.*;
import shipments.Shipment;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class ReturnsClaimsPanel extends JPanel {
    private static final Color DEEP_NAVY = new Color(0x0F, 0x29, 0x4A);
    private static final Color NAVY_HOVER = new Color(0x18, 0x3B, 0x66);
    private static final Color SLATE_GRAY = new Color(0x47, 0x55, 0x69);
    private static final Color COOL_MIST = new Color(0xF8, 0xFA, 0xFC);
    private static final Color PURE_WHITE = Color.WHITE;
    private static final Color BORDER_LIGHT = new Color(0xE2, 0xE8, 0xF0);
    private static final Color BORDER_INPUT = new Color(0xCB, 0xD5, 0xE1);
    private static final Color ERROR_RED = new Color(0xDC, 0x26, 0x26);
    private static final Color SUCCESS_GREEN = new Color(0x15, 0x80, 0x3D);

    private final ShippingPlatformFacade facade;

    // Returns UI
    private final DefaultListModel<Shipment> eligibleShipmentsModel = new DefaultListModel<>();
    private final JList<Shipment> eligibleShipmentsList = new JList<>(eligibleShipmentsModel);
    private final JComboBox<String> returnShipmentCombo = new JComboBox<>();
    private final JComboBox<ReturnReason> returnReasonCombo = new JComboBox<>(ReturnReason.values());
    private final JTextArea returnCommentsArea = new JTextArea(3, 20);
    private final JLabel returnFeedbackLabel = new JLabel("Select an eligible shipment to initiate a return request.");

    private final DefaultTableModel returnsTableModel;
    private final JTable returnsTable;
    private final JTextField returnNotesField = new JTextField();
    private JPanel returnStaffBar;

    // Claims UI
    private final JComboBox<String> claimShipmentCombo = new JComboBox<>();
    private final JComboBox<ClaimType> claimTypeCombo = new JComboBox<>(ClaimType.values());
    private final JTextArea claimDescArea = new JTextArea(4, 20);
    private final JLabel claimFeedbackLabel = new JLabel("Submit a claim for a damaged, lost, or delayed shipment.");

    private final DefaultTableModel claimsTableModel;
    private final JTable claimsTable;
    private final JTextField claimResolutionField = new JTextField();
    private final JTextField claimCompField = new JTextField("0.0");
    private JPanel claimStaffBar;

    public ReturnsClaimsPanel(ShippingPlatformFacade facade) {
        this.facade = facade;
        setLayout(new BorderLayout());
        setBackground(COOL_MIST);
        setBorder(new EmptyBorder(16, 24, 16, 24));

        // Build Returns Table Model
        String[] returnCols = {"Return ID", "Shipment", "Reason", "Requested By", "Date", "Reverse Pickup", "Status", "Notes"};
        returnsTableModel = new DefaultTableModel(returnCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        returnsTable = styleTable(new JTable(returnsTableModel));

        // Build Claims Table Model
        String[] claimCols = {"Claim ID", "Shipment", "Type", "Submitted By", "Date", "Status", "Comp (EGP)", "Resolution"};
        claimsTableModel = new DefaultTableModel(claimCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        claimsTable = styleTable(new JTable(claimsTableModel));

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("Segoe UI", Font.BOLD, 13));
        tabs.addTab("Returns Management", buildReturnsTab());
        tabs.addTab("Claims & Resolutions", buildClaimsTab());

        add(tabs, BorderLayout.CENTER);
        refreshView();
    }

    private JPanel buildReturnsTab() {
        JPanel page = new JPanel(new GridBagLayout());
        page.setBackground(COOL_MIST);
        page.setBorder(new EmptyBorder(14, 0, 0, 0));

        GridBagConstraints outer = new GridBagConstraints();
        outer.gridy = 0;
        outer.fill = GridBagConstraints.BOTH;
        outer.weighty = 1.0;

        // Left: Eligible Shipments + Submit Return Form
        JPanel formCard = createCardPanel(new BorderLayout(0, 10));

        JPanel eligibleTop = new JPanel(new BorderLayout(0, 6));
        eligibleTop.setOpaque(false);
        JLabel eligTitle = new JLabel("Eligible Shipments for Return (<= 14 days & Delivered)");
        eligTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        eligTitle.setForeground(DEEP_NAVY);

        eligibleShipmentsList.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        eligibleShipmentsList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        eligibleShipmentsList.addListSelectionListener(e -> {
            Shipment sel = eligibleShipmentsList.getSelectedValue();
            if (sel != null) {
                selectComboByPrefix(returnShipmentCombo, sel.getShipmentId());
            }
        });
        JScrollPane eligScroll = new JScrollPane(eligibleShipmentsList);
        eligScroll.setPreferredSize(new Dimension(0, 110));
        eligScroll.setBorder(new LineBorder(BORDER_LIGHT, 1));
        eligibleTop.add(eligTitle, BorderLayout.NORTH);
        eligibleTop.add(eligScroll, BorderLayout.CENTER);

        JPanel fieldsPanel = new JPanel(new GridBagLayout());
        fieldsPanel.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1.0;

        int r = 0;
        g.gridy = r++; g.insets = new Insets(4, 0, 3, 0);
        fieldsPanel.add(createFieldLabel("Target Shipment (all tracked shown to test validation chain)"), g);
        returnShipmentCombo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        returnShipmentCombo.setPreferredSize(new Dimension(0, 30));
        g.gridy = r++; g.insets = new Insets(0, 0, 8, 0);
        fieldsPanel.add(returnShipmentCombo, g);

        g.gridy = r++; g.insets = new Insets(0, 0, 3, 0);
        fieldsPanel.add(createFieldLabel("Return Reason"), g);
        returnReasonCombo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        returnReasonCombo.setPreferredSize(new Dimension(0, 30));
        g.gridy = r++; g.insets = new Insets(0, 0, 8, 0);
        fieldsPanel.add(returnReasonCombo, g);

        g.gridy = r++; g.insets = new Insets(0, 0, 3, 0);
        fieldsPanel.add(createFieldLabel("Details / Comments"), g);
        returnCommentsArea.setLineWrap(true);
        returnCommentsArea.setWrapStyleWord(true);
        returnCommentsArea.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        JScrollPane commScroll = new JScrollPane(returnCommentsArea);
        commScroll.setBorder(new LineBorder(BORDER_INPUT, 1));
        g.gridy = r++; g.insets = new Insets(0, 0, 10, 0);
        fieldsPanel.add(commScroll, g);

        JButton submitReturnBtn = createPrimaryButton("Submit Return Request", 0, 34);
        submitReturnBtn.addActionListener(e -> handleSubmitReturn());
        g.gridy = r++; g.insets = new Insets(0, 0, 6, 0);
        fieldsPanel.add(submitReturnBtn, g);

        returnFeedbackLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        returnFeedbackLabel.setForeground(SLATE_GRAY);
        g.gridy = r;
        fieldsPanel.add(returnFeedbackLabel, g);

        formCard.add(eligibleTop, BorderLayout.NORTH);
        formCard.add(fieldsPanel, BorderLayout.CENTER);

        // Right: Return Requests Table & Staff Approval Controls
        JPanel tableCard = createCardPanel(new BorderLayout(0, 10));
        JLabel tblTitle = new JLabel("Return Requests");
        tblTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        tblTitle.setForeground(DEEP_NAVY);

        JScrollPane retScroll = new JScrollPane(returnsTable);
        retScroll.setBorder(new LineBorder(BORDER_LIGHT, 1));

        returnStaffBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        returnStaffBar.setBackground(COOL_MIST);
        returnStaffBar.setBorder(new CompoundBorder(
                new LineBorder(BORDER_LIGHT, 1),
                new EmptyBorder(4, 8, 4, 8)
        ));
        returnNotesField.setPreferredSize(new Dimension(170, 30));
        styleInput(returnNotesField);
        returnNotesField.setToolTipText("Staff review / rejection notes");

        JButton approveRetBtn = createPrimaryButton("Approve & Schedule Pickup", 175, 30);
        JButton rejectRetBtn = createSecondaryButton("Reject", 80, 30);
        JButton completeRetBtn = createSecondaryButton("Complete Return", 125, 30);

        approveRetBtn.addActionListener(e -> handleApproveReturn());
        rejectRetBtn.addActionListener(e -> handleRejectReturn());
        completeRetBtn.addActionListener(e -> handleCompleteReturn());

        returnStaffBar.add(new JLabel("Notes:"));
        returnStaffBar.add(returnNotesField);
        returnStaffBar.add(approveRetBtn);
        returnStaffBar.add(rejectRetBtn);
        returnStaffBar.add(completeRetBtn);

        tableCard.add(tblTitle, BorderLayout.NORTH);
        tableCard.add(retScroll, BorderLayout.CENTER);
        tableCard.add(returnStaffBar, BorderLayout.SOUTH);

        outer.gridx = 0; outer.weightx = 0.38; outer.insets = new Insets(0, 0, 0, 12);
        page.add(formCard, outer);
        outer.gridx = 1; outer.weightx = 0.62; outer.insets = new Insets(0, 0, 0, 0);
        page.add(tableCard, outer);

        return page;
    }

    private JPanel buildClaimsTab() {
        JPanel page = new JPanel(new GridBagLayout());
        page.setBackground(COOL_MIST);
        page.setBorder(new EmptyBorder(14, 0, 0, 0));

        GridBagConstraints outer = new GridBagConstraints();
        outer.gridy = 0;
        outer.fill = GridBagConstraints.BOTH;
        outer.weighty = 1.0;

        // Left: Claim Submission Form
        JPanel formCard = createCardPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 1.0;

        int r = 0;
        JLabel title = new JLabel("File a Shipping Claim");
        title.setFont(new Font("Segoe UI", Font.BOLD, 15));
        title.setForeground(DEEP_NAVY);
        g.gridy = r++; g.insets = new Insets(0, 0, 12, 0);
        formCard.add(title, g);

        g.gridy = r++; g.insets = new Insets(0, 0, 3, 0);
        formCard.add(createFieldLabel("Shipment"), g);
        claimShipmentCombo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        claimShipmentCombo.setPreferredSize(new Dimension(0, 32));
        g.gridy = r++; g.insets = new Insets(0, 0, 10, 0);
        formCard.add(claimShipmentCombo, g);

        g.gridy = r++; g.insets = new Insets(0, 0, 3, 0);
        formCard.add(createFieldLabel("Claim Type"), g);
        claimTypeCombo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        claimTypeCombo.setPreferredSize(new Dimension(0, 32));
        g.gridy = r++; g.insets = new Insets(0, 0, 10, 0);
        formCard.add(claimTypeCombo, g);

        g.gridy = r++; g.insets = new Insets(0, 0, 3, 0);
        formCard.add(createFieldLabel("Incident Description (min 10 chars)"), g);
        claimDescArea.setLineWrap(true);
        claimDescArea.setWrapStyleWord(true);
        claimDescArea.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        JScrollPane descScroll = new JScrollPane(claimDescArea);
        descScroll.setBorder(new LineBorder(BORDER_INPUT, 1));
        g.gridy = r++; g.insets = new Insets(0, 0, 12, 0);
        formCard.add(descScroll, g);

        JButton submitClaimBtn = createPrimaryButton("Submit Claim", 0, 36);
        submitClaimBtn.addActionListener(e -> handleSubmitClaim());
        g.gridy = r++; g.insets = new Insets(0, 0, 8, 0);
        formCard.add(submitClaimBtn, g);

        claimFeedbackLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        claimFeedbackLabel.setForeground(SLATE_GRAY);
        g.gridy = r; g.weighty = 1.0; g.anchor = GridBagConstraints.NORTHWEST;
        formCard.add(claimFeedbackLabel, g);

        // Right: Claims Table + Staff Resolution Bar
        JPanel tableCard = createCardPanel(new BorderLayout(0, 10));
        JLabel tblTitle = new JLabel("Submitted Claims & Resolutions");
        tblTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        tblTitle.setForeground(DEEP_NAVY);

        JScrollPane claimsScroll = new JScrollPane(claimsTable);
        claimsScroll.setBorder(new LineBorder(BORDER_LIGHT, 1));

        claimStaffBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        claimStaffBar.setBackground(COOL_MIST);
        claimStaffBar.setBorder(new CompoundBorder(
                new LineBorder(BORDER_LIGHT, 1),
                new EmptyBorder(4, 8, 4, 8)
        ));
        claimResolutionField.setPreferredSize(new Dimension(170, 30));
        styleInput(claimResolutionField);
        claimResolutionField.setToolTipText("Resolution details");

        claimCompField.setPreferredSize(new Dimension(65, 30));
        styleInput(claimCompField);
        claimCompField.setToolTipText("Compensation EGP");

        JButton reviewBtn = createSecondaryButton("Review", 75, 30);
        JButton approveClaimBtn = createPrimaryButton("Approve", 85, 30);
        JButton rejectClaimBtn = createSecondaryButton("Reject", 75, 30);

        reviewBtn.addActionListener(e -> handleReviewClaim());
        approveClaimBtn.addActionListener(e -> handleApproveClaim());
        rejectClaimBtn.addActionListener(e -> handleRejectClaim());

        claimStaffBar.add(new JLabel("Resolution:"));
        claimStaffBar.add(claimResolutionField);
        claimStaffBar.add(new JLabel("EGP:"));
        claimStaffBar.add(claimCompField);
        claimStaffBar.add(reviewBtn);
        claimStaffBar.add(approveClaimBtn);
        claimStaffBar.add(rejectClaimBtn);

        tableCard.add(tblTitle, BorderLayout.NORTH);
        tableCard.add(claimsScroll, BorderLayout.CENTER);
        tableCard.add(claimStaffBar, BorderLayout.SOUTH);

        outer.gridx = 0; outer.weightx = 0.36; outer.insets = new Insets(0, 0, 0, 12);
        page.add(formCard, outer);
        outer.gridx = 1; outer.weightx = 0.64; outer.insets = new Insets(0, 0, 0, 0);
        page.add(tableCard, outer);

        return page;
    }

    public void refreshView() {
        eligibleShipmentsModel.clear();
        for (Shipment s : facade.getEligibleShipmentsForReturn()) {
            eligibleShipmentsModel.addElement(s);
        }

        returnShipmentCombo.removeAllItems();
        claimShipmentCombo.removeAllItems();
        for (Shipment s : facade.getAllTrackedShipments()) {
            String item = s.getShipmentId() + " | " + s.getStatus().getDisplayName() + " (" + s.getCourierName() + ")";
            returnShipmentCombo.addItem(item);
            claimShipmentCombo.addItem(item);
        }

        returnsTableModel.setRowCount(0);
        for (ReturnRequest req : facade.getVisibleReturnRequests()) {
            returnsTableModel.addRow(new Object[]{
                    req.getReturnId(),
                    req.getShipmentId(),
                    req.getReason().getDisplayName(),
                    req.getRequestedByName(),
                    req.getFormattedDate(),
                    req.getReturnPickupId() != null ? req.getReturnPickupId() : "-",
                    req.getStatus().getDisplayName(),
                    req.getResolutionNotes() != null ? req.getResolutionNotes() : req.getComments()
            });
        }

        claimsTableModel.setRowCount(0);
        for (Claim c : facade.getVisibleClaims()) {
            claimsTableModel.addRow(new Object[]{
                    c.getClaimId(),
                    c.getShipmentId(),
                    c.getClaimType().getDisplayName(),
                    c.getSubmittedByName(),
                    c.getFormattedSubmissionDate(),
                    c.getStatus().getDisplayName(),
                    String.format("%.2f", c.getCompensationAmount()),
                    c.getResolutionDetails() != null ? c.getResolutionDetails() : c.getDescription()
            });
        }

        returnStaffBar.setVisible(facade.canCurrentUserReviewReturns());
        claimStaffBar.setVisible(facade.canCurrentUserReviewClaims());
    }

    private void handleSubmitReturn() {
        String shipmentId = extractShipmentId((String) returnShipmentCombo.getSelectedItem());
        if (shipmentId == null) {
            setFeedback(returnFeedbackLabel, "No shipment selected.", ERROR_RED);
            return;
        }
        try {
            ReturnRequest req = facade.submitReturnRequest(
                    shipmentId,
                    (ReturnReason) returnReasonCombo.getSelectedItem(),
                    returnCommentsArea.getText()
            );
            returnCommentsArea.setText("");
            refreshView();
            setFeedback(returnFeedbackLabel, "Return " + req.getReturnId() + " submitted for " + req.getShipmentId() + ".", SUCCESS_GREEN);
        } catch (RuntimeException ex) {
            setFeedback(returnFeedbackLabel, ex.getMessage(), ERROR_RED);
        }
    }

    private void handleApproveReturn() {
        String id = getSelectedId(returnsTable, returnsTableModel, returnFeedbackLabel, "Select a return request row first.");
        if (id == null) return;
        try {
            ReturnRequest req = facade.approveReturnRequest(id, returnNotesField.getText());
            returnNotesField.setText("");
            refreshView();
            setFeedback(returnFeedbackLabel,
                    "Return " + req.getReturnId() + " approved; reverse pickup " + req.getReturnPickupId() + " scheduled in Dispatch.",
                    SUCCESS_GREEN);
        } catch (RuntimeException ex) {
            setFeedback(returnFeedbackLabel, ex.getMessage(), ERROR_RED);
        }
    }

    private void handleRejectReturn() {
        String id = getSelectedId(returnsTable, returnsTableModel, returnFeedbackLabel, "Select a return request row first.");
        if (id == null) return;
        try {
            ReturnRequest req = facade.rejectReturnRequest(id, returnNotesField.getText());
            returnNotesField.setText("");
            refreshView();
            setFeedback(returnFeedbackLabel, "Return " + req.getReturnId() + " rejected.", SUCCESS_GREEN);
        } catch (RuntimeException ex) {
            setFeedback(returnFeedbackLabel, ex.getMessage(), ERROR_RED);
        }
    }

    private void handleCompleteReturn() {
        String id = getSelectedId(returnsTable, returnsTableModel, returnFeedbackLabel, "Select a return request row first.");
        if (id == null) return;
        try {
            ReturnRequest req = facade.completeReturnRequest(id, returnNotesField.getText());
            returnNotesField.setText("");
            refreshView();
            setFeedback(returnFeedbackLabel,
                    "Return " + req.getReturnId() + " completed; shipment " + req.getShipmentId() + " moved to RETURNED.",
                    SUCCESS_GREEN);
        } catch (RuntimeException ex) {
            setFeedback(returnFeedbackLabel, ex.getMessage(), ERROR_RED);
        }
    }

    private void handleSubmitClaim() {
        String shipmentId = extractShipmentId((String) claimShipmentCombo.getSelectedItem());
        if (shipmentId == null) {
            setFeedback(claimFeedbackLabel, "No shipment selected.", ERROR_RED);
            return;
        }
        try {
            Claim claim = facade.submitClaim(
                    shipmentId,
                    (ClaimType) claimTypeCombo.getSelectedItem(),
                    claimDescArea.getText()
            );
            claimDescArea.setText("");
            refreshView();
            setFeedback(claimFeedbackLabel, "Claim " + claim.getClaimId() + " submitted for " + claim.getShipmentId() + ".", SUCCESS_GREEN);
        } catch (RuntimeException ex) {
            setFeedback(claimFeedbackLabel, ex.getMessage(), ERROR_RED);
        }
    }

    private void handleReviewClaim() {
        String id = getSelectedId(claimsTable, claimsTableModel, claimFeedbackLabel, "Select a claim row first.");
        if (id == null) return;
        try {
            facade.markClaimUnderReview(id);
            refreshView();
            setFeedback(claimFeedbackLabel, "Claim " + id + " marked Under Review.", SUCCESS_GREEN);
        } catch (RuntimeException ex) {
            setFeedback(claimFeedbackLabel, ex.getMessage(), ERROR_RED);
        }
    }

    private void handleApproveClaim() {
        String id = getSelectedId(claimsTable, claimsTableModel, claimFeedbackLabel, "Select a claim row first.");
        if (id == null) return;
        try {
            double comp = Double.parseDouble(claimCompField.getText().trim());
            facade.approveClaim(id, claimResolutionField.getText(), comp);
            claimResolutionField.setText("");
            claimCompField.setText("0.0");
            refreshView();
            setFeedback(claimFeedbackLabel, "Claim " + id + " approved.", SUCCESS_GREEN);
        } catch (NumberFormatException ex) {
            setFeedback(claimFeedbackLabel, "Enter a valid numeric compensation amount.", ERROR_RED);
        } catch (RuntimeException ex) {
            setFeedback(claimFeedbackLabel, ex.getMessage(), ERROR_RED);
        }
    }

    private void handleRejectClaim() {
        String id = getSelectedId(claimsTable, claimsTableModel, claimFeedbackLabel, "Select a claim row first.");
        if (id == null) return;
        try {
            facade.rejectClaim(id, claimResolutionField.getText());
            claimResolutionField.setText("");
            refreshView();
            setFeedback(claimFeedbackLabel, "Claim " + id + " rejected.", SUCCESS_GREEN);
        } catch (RuntimeException ex) {
            setFeedback(claimFeedbackLabel, ex.getMessage(), ERROR_RED);
        }
    }

    private String getSelectedId(JTable table, DefaultTableModel model, JLabel feedback, String emptyMsg) {
        int row = table.getSelectedRow();
        if (row < 0) {
            setFeedback(feedback, emptyMsg, ERROR_RED);
            return null;
        }
        return (String) model.getValueAt(row, 0);
    }

    private String extractShipmentId(String comboText) {
        if (comboText == null || !comboText.contains(" | ")) {
            return null;
        }
        return comboText.split(" \\| ")[0].trim();
    }

    private void selectComboByPrefix(JComboBox<String> combo, String prefix) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            String item = combo.getItemAt(i);
            if (item != null && item.startsWith(prefix + " |")) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private void setFeedback(JLabel label, String msg, Color color) {
        label.setForeground(color);
        label.setText("<html><body style='width: 310px;'>" + msg + "</body></html>");
    }

    private JTable styleTable(JTable table) {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(26);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        table.getTableHeader().setBackground(COOL_MIST);
        table.getTableHeader().setForeground(DEEP_NAVY);
        table.setGridColor(BORDER_LIGHT);
        return table;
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

    private JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.BOLD, 11));
        label.setForeground(DEEP_NAVY);
        return label;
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
