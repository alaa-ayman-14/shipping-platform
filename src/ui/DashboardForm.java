package ui;

import auth.Address;
import auth.Role;
import auth.User;
import facade.ShippingPlatformFacade;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.font.TextAttribute;
import java.util.Map;

public class DashboardForm {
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

    private static final Border INPUT_DEFAULT_BORDER = new CompoundBorder(
            new LineBorder(BORDER_INPUT, 1),
            new EmptyBorder(4, 9, 4, 9)
    );
    private static final Border INPUT_FOCUS_BORDER = new CompoundBorder(
            new LineBorder(ELECTRIC_CYAN, 2),
            new EmptyBorder(3, 8, 3, 8)
    );
    private static final Border INPUT_READONLY_BORDER = new CompoundBorder(
            new LineBorder(BORDER_LIGHT, 1),
            new EmptyBorder(4, 9, 4, 9)
    );

    private enum AddressMode { VIEW, ADD, EDIT }

    private final JPanel rootPanel;
    private final ShippingPlatformFacade facade;

    private final CardLayout contentLayout = new CardLayout();
    private final JPanel contentCards = new JPanel(contentLayout);

    private JButton overviewNavBtn;
    private JButton addressNavBtn;

    private JButton dispatchNavBtn;
    private PickupDispatchPanel dispatchPanel;

    private JButton shipmentsNavBtn;
    private ShipmentCreationPanel shipmentsPanel;

    private JButton courierNavBtn;
    private CourierManagementPanel courierPanel;

    private final DefaultListModel<Address> listModel = new DefaultListModel<>();
    private final JList<Address> addressList = new JList<>(listModel);

    private final JTextField labelField = createStyledTextField();
    private final JTextField contactField = createStyledTextField();
    private final JTextField phoneField = createStyledTextField();
    private final JTextField streetField = createStyledTextField();
    private final JTextField cityField = createStyledTextField();
    private final JTextField countryField = createStyledTextField();

    private AddressMode addressMode = AddressMode.ADD;
    private Address activeAddress = null;
    private boolean isSyncingList = false;

    private JLabel addressFormTitle;
    private JLabel addressIdLabel;
    private JButton newAddressBtn;
    private JButton editAddressBtn;
    private JButton deleteAddressBtn;
    private JButton saveAddressBtn;
    private JButton cancelEditBtn;

    public DashboardForm(ShippingPlatformFacade facade, Runnable onLogout) {
        this.facade = facade;
        rootPanel = new JPanel(new BorderLayout());
        rootPanel.setBackground(COOL_MIST);

        rootPanel.add(buildTopNavBar(onLogout), BorderLayout.NORTH);

        contentCards.setBackground(COOL_MIST);
        contentCards.add(buildOverviewPage(), "OVERVIEW");
        contentCards.add(buildAddressBookPage(), "ADDRESSES");

        dispatchPanel = new PickupDispatchPanel(facade);
        contentCards.add(dispatchPanel, "DISPATCH");

        shipmentsPanel = new ShipmentCreationPanel(facade);
        contentCards.add(shipmentsPanel, "SHIPMENTS");
        courierPanel = new CourierManagementPanel(facade);
        contentCards.add(courierPanel, "COURIERS");

        rootPanel.add(contentCards, BorderLayout.CENTER);

        setActiveTab("OVERVIEW");
        refreshAddresses();
        if (!listModel.isEmpty()) {
            isSyncingList = true;
            addressList.setSelectedIndex(0);
            isSyncingList = false;
            enterViewMode(listModel.get(0));
        } else {
            enterAddMode();
        }
    }

    private JPanel buildTopNavBar(Runnable onLogout) {
        JPanel nav = new JPanel(new BorderLayout());
        nav.setBackground(DEEP_NAVY);
        nav.setPreferredSize(new Dimension(0, 56));
        nav.setBorder(new EmptyBorder(0, 24, 0, 24));

        JPanel leftCluster = new JPanel(new FlowLayout(FlowLayout.LEFT, 24, 0));
        leftCluster.setOpaque(false);

        Font wordmarkFont = new Font("Segoe UI", Font.BOLD, 20)
                .deriveFont(Map.of(TextAttribute.TRACKING, -0.03));
        JLabel brand = new JLabel("Cartage");
        brand.setForeground(PURE_WHITE);
        brand.setFont(wordmarkFont);
        brand.setBorder(new EmptyBorder(14, 0, 14, 8));

        overviewNavBtn = createNavTabButton("Overview");
        addressNavBtn = createNavTabButton("Address Book");

        overviewNavBtn.addActionListener(e -> setActiveTab("OVERVIEW"));
        addressNavBtn.addActionListener(e -> setActiveTab("ADDRESSES"));

        leftCluster.add(brand);
        leftCluster.add(overviewNavBtn);
        leftCluster.add(addressNavBtn);

        dispatchNavBtn = createNavTabButton("Dispatch");
        dispatchNavBtn.addActionListener(e -> {
            dispatchPanel.refreshView();
            setActiveTab("DISPATCH");
        });
        leftCluster.add(dispatchNavBtn);

        shipmentsNavBtn = createNavTabButton("Shipments");
        shipmentsNavBtn.addActionListener(e -> {
            shipmentsPanel.refreshView();
            setActiveTab("SHIPMENTS");
        });
        leftCluster.add(shipmentsNavBtn);

        User currentUser = facade.getCurrentUser();

        if (currentUser.getRole() == Role.ADMIN) {
            courierNavBtn = createNavTabButton("Couriers");

            courierNavBtn.addActionListener(e -> {
                setActiveTab("COURIERS");
            });

            leftCluster.add(courierNavBtn);
        }

        JPanel rightCluster = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 12));
        rightCluster.setOpaque(false);

        JLabel userNameLabel = new JLabel(currentUser.getName());
        userNameLabel.setForeground(PURE_WHITE);
        userNameLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        JLabel roleBadge = new JLabel(currentUser.getRole().name());
        roleBadge.setFont(new Font("Segoe UI", Font.BOLD, 10));
        roleBadge.setForeground(DEEP_NAVY);
        roleBadge.setBackground(ELECTRIC_CYAN);
        roleBadge.setOpaque(true);
        roleBadge.setBorder(new EmptyBorder(3, 8, 3, 8));

        JButton logoutBtn = createHeaderButton("Sign out");
        logoutBtn.addActionListener(e -> {
            facade.logout();
            onLogout.run();
        });

        rightCluster.add(userNameLabel);
        rightCluster.add(roleBadge);
        rightCluster.add(logoutBtn);

        nav.add(leftCluster, BorderLayout.WEST);
        nav.add(rightCluster, BorderLayout.EAST);
        return nav;
    }

    private JButton createNavTabButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setForeground(new Color(0xCB, 0xD5, 0xE1));
        btn.setPreferredSize(new Dimension(115, 56));
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setBorder(new EmptyBorder(0, 4, 0, 4));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private void setActiveTab(String tabKey) {
        contentLayout.show(contentCards, tabKey);
        styleNavTab(overviewNavBtn, "OVERVIEW".equals(tabKey));
        styleNavTab(addressNavBtn, "ADDRESSES".equals(tabKey));
        styleNavTab(dispatchNavBtn, "DISPATCH".equals(tabKey));
        styleNavTab(shipmentsNavBtn, "SHIPMENTS".equals(tabKey));
        styleNavTab(courierNavBtn, "COURIERS".equals(tabKey));
    }

    private void styleNavTab(JButton btn, boolean active) {
        if (btn == null) {
            return;
        }
        btn.setForeground(active ? PURE_WHITE : new Color(0x94, 0xA3, 0xB8));
        btn.setBorder(active
                ? new MatteBorder(0, 0, 3, 0, ELECTRIC_CYAN)
                : new EmptyBorder(0, 0, 3, 0));
    }

    private JPanel buildOverviewPage() {
        JPanel page = new JPanel(new GridBagLayout());
        page.setBackground(COOL_MIST);
        page.setBorder(new EmptyBorder(24, 24, 24, 24));

        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(PURE_WHITE);
        card.setBorder(new CompoundBorder(
                new LineBorder(BORDER_LIGHT, 1),
                new EmptyBorder(28, 32, 28, 32)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        User user = facade.getCurrentUser();

        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 6, 0);
        JLabel title = new JLabel("Welcome, " + user.getName());
        title.setFont(new Font("Segoe UI", Font.BOLD, 21));
        title.setForeground(DEEP_NAVY);
        card.add(title, gbc);

        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 20, 0);
        JTextArea desc = new JTextArea(
                "Your workspace is active. Use the navigation bar above to manage saved addresses, "
                        + "create shipments with courier rate comparison, and handle dispatch queues."
        );
        desc.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        desc.setForeground(SLATE_GRAY);
        desc.setLineWrap(true);
        desc.setWrapStyleWord(true);
        desc.setEditable(false);
        desc.setFocusable(false);
        desc.setOpaque(false);
        desc.setBorder(null);
        desc.setColumns(42);
        desc.setSize(new Dimension(460, Short.MAX_VALUE));
        card.add(desc, gbc);

        JPanel proxyBox = new JPanel(new GridBagLayout());
        proxyBox.setBackground(COOL_MIST);
        proxyBox.setBorder(new CompoundBorder(
                new LineBorder(BORDER_LIGHT, 1),
                new EmptyBorder(14, 16, 14, 16)
        ));

        GridBagConstraints pGbc = new GridBagConstraints();
        pGbc.gridx = 0;
        pGbc.weightx = 1.0;
        pGbc.anchor = GridBagConstraints.WEST;

        JLabel proxyHeading = new JLabel("Role Access Check (Protection Proxy)");
        proxyHeading.setFont(new Font("Segoe UI", Font.BOLD, 12));
        proxyHeading.setForeground(DEEP_NAVY);
        pGbc.gridy = 0;
        pGbc.fill = GridBagConstraints.HORIZONTAL;
        pGbc.insets = new Insets(0, 0, 10, 0);
        proxyBox.add(proxyHeading, pGbc);

        JPanel btnRow = new JPanel();
        btnRow.setLayout(new BoxLayout(btnRow, BoxLayout.X_AXIS));
        btnRow.setOpaque(false);

        JButton testBookBtn = createPrimaryButton("Book Shipment", 145, 36);
        JButton testCancelBtn = createSecondaryButton("Cancel Pickup", 145, 36);
        testBookBtn.setMaximumSize(new Dimension(145, 36));
        testCancelBtn.setMaximumSize(new Dimension(145, 36));
        btnRow.add(testBookBtn);
        btnRow.add(Box.createHorizontalStrut(10));
        btnRow.add(testCancelBtn);

        pGbc.gridy = 1;
        pGbc.fill = GridBagConstraints.NONE;
        pGbc.insets = new Insets(0, 0, 10, 0);
        proxyBox.add(btnRow, pGbc);

        JLabel proxyFeedback = new JLabel("Test role enforcement for " + user.getRole() + ".");
        proxyFeedback.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        proxyFeedback.setForeground(SLATE_GRAY);
        pGbc.gridy = 2;
        pGbc.fill = GridBagConstraints.HORIZONTAL;
        pGbc.insets = new Insets(0, 0, 0, 0);
        proxyBox.add(proxyFeedback, pGbc);

        testBookBtn.addActionListener(e -> {
            try {
                String msg = facade.getProtectedService().bookShipment("SHP-1001");
                proxyFeedback.setForeground(SUCCESS_GREEN);
                proxyFeedback.setText(msg);
            } catch (SecurityException ex) {
                proxyFeedback.setForeground(ERROR_RED);
                proxyFeedback.setText(ex.getMessage());
            }
        });

        testCancelBtn.addActionListener(e -> {
            try {
                String msg = facade.getProtectedService().cancelPickup("SHP-1001");
                proxyFeedback.setForeground(SUCCESS_GREEN);
                proxyFeedback.setText(msg);
            } catch (SecurityException ex) {
                proxyFeedback.setForeground(ERROR_RED);
                proxyFeedback.setText(ex.getMessage());
            }
        });

        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 0, 0);
        card.add(proxyBox, gbc);

        page.add(card);
        return page;
    }

    private JPanel buildAddressBookPage() {
        JPanel page = new JPanel(new GridBagLayout());
        page.setBackground(COOL_MIST);
        page.setBorder(new EmptyBorder(20, 24, 20, 24));

        GridBagConstraints outer = new GridBagConstraints();
        outer.gridy = 0;
        outer.fill = GridBagConstraints.BOTH;
        outer.weighty = 1.0;

        JPanel listCard = new JPanel(new BorderLayout(0, 12));
        listCard.setBackground(PURE_WHITE);
        listCard.setBorder(new CompoundBorder(
                new LineBorder(BORDER_LIGHT, 1),
                new EmptyBorder(20, 20, 20, 20)
        ));

        JLabel listTitle = new JLabel("Saved Addresses");
        listTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        listTitle.setForeground(DEEP_NAVY);

        addressList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        addressList.setBackground(PURE_WHITE);
        addressList.setCellRenderer(new AddressCellRenderer());
        addressList.addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || isSyncingList) return;
            Address selected = addressList.getSelectedValue();
            if (selected != null) {
                enterViewMode(selected);
            }
        });

        JScrollPane scrollPane = new JScrollPane(addressList);
        scrollPane.setBorder(new LineBorder(BORDER_LIGHT, 1));

        JButton cloneBtn = createSecondaryButton("Duplicate to Edit", 0, 36);
        cloneBtn.addActionListener(e -> {
            Address selected = addressList.getSelectedValue();
            if (selected == null) {
                JOptionPane.showMessageDialog(rootPanel, "Select an address from the list first.", "No Selection", JOptionPane.WARNING_MESSAGE);
                return;
            }
            Address cloned = facade.cloneAddress(selected.getAddressId());
            refreshAddresses();
            selectAddressById(cloned.getAddressId());
            enterEditMode(cloned);
        });

        listCard.add(listTitle, BorderLayout.NORTH);
        listCard.add(scrollPane, BorderLayout.CENTER);
        listCard.add(cloneBtn, BorderLayout.SOUTH);

        JPanel formCard = new JPanel(new GridBagLayout());
        formCard.setBackground(PURE_WHITE);
        formCard.setBorder(new CompoundBorder(
                new LineBorder(BORDER_LIGHT, 1),
                new EmptyBorder(20, 22, 20, 22)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        int row = 0;

        JPanel headerRow = new JPanel(new BorderLayout(12, 0));
        headerRow.setOpaque(false);

        JPanel titleStack = new JPanel();
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        titleStack.setOpaque(false);

        addressFormTitle = new JLabel("Address Details");
        addressFormTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        addressFormTitle.setForeground(DEEP_NAVY);
        addressFormTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        addressIdLabel = new JLabel(" ");
        addressIdLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        addressIdLabel.setForeground(SLATE_GRAY);
        addressIdLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        titleStack.add(addressFormTitle);
        titleStack.add(addressIdLabel);

        newAddressBtn = createSecondaryButton("+ New Address", 118, 32);
        newAddressBtn.addActionListener(e -> enterAddMode());

        JPanel newBtnWrap = new JPanel(new GridBagLayout());
        newBtnWrap.setOpaque(false);
        newBtnWrap.add(newAddressBtn);

        headerRow.add(titleStack, BorderLayout.WEST);
        headerRow.add(newBtnWrap, BorderLayout.EAST);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 12, 0);
        formCard.add(headerRow, gbc);

        row = addCompactField(formCard, gbc, row, "Label (e.g. Warehouse, Home)", labelField);
        row = addCompactField(formCard, gbc, row, "Contact name", contactField);
        row = addCompactField(formCard, gbc, row, "Phone number", phoneField);
        row = addCompactField(formCard, gbc, row, "Street address", streetField);

        JPanel cityCountryRow = new JPanel(new GridBagLayout());
        cityCountryRow.setOpaque(false);
        GridBagConstraints cc = new GridBagConstraints();
        cc.gridy = 0;
        cc.fill = GridBagConstraints.HORIZONTAL;
        cc.weightx = 0.5;

        cc.gridx = 0;
        cc.insets = new Insets(0, 0, 3, 8);
        cityCountryRow.add(createFieldLabel("City"), cc);

        cc.gridx = 1;
        cc.insets = new Insets(0, 0, 3, 0);
        cityCountryRow.add(createFieldLabel("Country"), cc);

        cc.gridy = 1;
        cc.gridx = 0;
        cc.insets = new Insets(0, 0, 0, 8);
        cityCountryRow.add(cityField, cc);

        cc.gridx = 1;
        cc.insets = new Insets(0, 0, 0, 0);
        cityCountryRow.add(countryField, cc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 10, 0);
        formCard.add(cityCountryRow, gbc);

        GridBagConstraints spacerGbc = new GridBagConstraints();
        spacerGbc.gridx = 0;
        spacerGbc.gridy = row++;
        spacerGbc.weighty = 1.0;
        spacerGbc.fill = GridBagConstraints.BOTH;
        formCard.add(Box.createGlue(), spacerGbc);

        JPanel actionBar = new JPanel(new BorderLayout(12, 0));
        actionBar.setOpaque(false);

        deleteAddressBtn = createDangerButton("Delete", 84, 36);
        deleteAddressBtn.addActionListener(e -> handleDeleteAddress());

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightActions.setOpaque(false);

        editAddressBtn = createPrimaryButton("Edit Address", 116, 36);
        editAddressBtn.addActionListener(e -> {
            if (activeAddress != null) {
                enterEditMode(activeAddress);
            }
        });

        cancelEditBtn = createSecondaryButton("Cancel", 80, 36);
        cancelEditBtn.addActionListener(e -> {
            if (activeAddress != null) {
                selectAddressById(activeAddress.getAddressId());
                enterViewMode(activeAddress);
            } else if (!listModel.isEmpty()) {
                Address first = listModel.get(0);
                selectAddressById(first.getAddressId());
                enterViewMode(first);
            }
        });

        saveAddressBtn = createPrimaryButton("Save Changes", 118, 36);
        saveAddressBtn.addActionListener(e -> handleSaveAddress());

        rightActions.add(cancelEditBtn);
        rightActions.add(editAddressBtn);
        rightActions.add(saveAddressBtn);

        actionBar.add(deleteAddressBtn, BorderLayout.WEST);
        actionBar.add(rightActions, BorderLayout.EAST);

        gbc.gridy = row;
        gbc.insets = new Insets(0, 0, 0, 0);
        formCard.add(actionBar, gbc);

        outer.gridx = 0;
        outer.weightx = 0.50;
        outer.insets = new Insets(0, 0, 0, 16);
        page.add(listCard, outer);

        outer.gridx = 1;
        outer.weightx = 0.50;
        outer.insets = new Insets(0, 0, 0, 0);
        page.add(formCard, outer);

        return page;
    }

    private int addCompactField(JPanel panel, GridBagConstraints gbc, int row, String labelText, JTextField field) {
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 3, 0);
        panel.add(createFieldLabel(labelText), gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 8, 0);
        panel.add(field, gbc);
        return row;
    }

    private void enterViewMode(Address addr) {
        addressMode = AddressMode.VIEW;
        activeAddress = addr;

        labelField.setText(addr.getLabel());
        contactField.setText(addr.getContactName());
        phoneField.setText(addr.getPhone());
        streetField.setText(addr.getStreet());
        cityField.setText(addr.getCity());
        countryField.setText(addr.getCountry());
        setFieldsEditable(false);

        addressFormTitle.setText("Address Details");
        addressIdLabel.setText(addr.getAddressId());

        newAddressBtn.setVisible(true);
        deleteAddressBtn.setVisible(true);
        editAddressBtn.setVisible(true);
        cancelEditBtn.setVisible(false);
        saveAddressBtn.setVisible(false);
        revalidateAddressPanel();
    }

    private void enterAddMode() {
        addressMode = AddressMode.ADD;

        isSyncingList = true;
        addressList.clearSelection();
        isSyncingList = false;

        labelField.setText("");
        contactField.setText("");
        phoneField.setText("");
        streetField.setText("");
        cityField.setText("");
        countryField.setText("");
        setFieldsEditable(true);

        addressFormTitle.setText("New Address");
        addressIdLabel.setText(" ");
        saveAddressBtn.setText("Save Address");

        newAddressBtn.setVisible(false);
        deleteAddressBtn.setVisible(false);
        editAddressBtn.setVisible(false);
        cancelEditBtn.setVisible(!listModel.isEmpty());
        saveAddressBtn.setVisible(true);
        revalidateAddressPanel();

        labelField.requestFocusInWindow();
    }

    private void enterEditMode(Address addr) {
        addressMode = AddressMode.EDIT;
        activeAddress = addr;

        labelField.setText(addr.getLabel());
        contactField.setText(addr.getContactName());
        phoneField.setText(addr.getPhone());
        streetField.setText(addr.getStreet());
        cityField.setText(addr.getCity());
        countryField.setText(addr.getCountry());
        setFieldsEditable(true);

        addressFormTitle.setText("Edit Address");
        addressIdLabel.setText(addr.getAddressId());
        saveAddressBtn.setText("Save Changes");

        newAddressBtn.setVisible(false);
        deleteAddressBtn.setVisible(true);
        editAddressBtn.setVisible(false);
        cancelEditBtn.setVisible(true);
        saveAddressBtn.setVisible(true);
        revalidateAddressPanel();

        labelField.requestFocusInWindow();
        labelField.selectAll();
    }

    private void handleSaveAddress() {
        String label = labelField.getText().trim();
        String contact = contactField.getText().trim();
        String phone = phoneField.getText().trim();
        String street = streetField.getText().trim();
        String city = cityField.getText().trim();
        String country = countryField.getText().trim();

        if (label.isEmpty() || street.isEmpty()) {
            JOptionPane.showMessageDialog(rootPanel, "Label and Street address are required.", "Missing Fields", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Address saved;
        if (addressMode == AddressMode.EDIT && activeAddress != null) {
            saved = facade.updateAddress(activeAddress.getAddressId(), label, contact, phone, street, city, country);
        } else {
            saved = facade.addAddress(label, contact, phone, street, city, country);
        }

        refreshAddresses();
        selectAddressById(saved.getAddressId());
        enterViewMode(saved);
    }

    private void handleDeleteAddress() {
        if (activeAddress == null) return;

        int confirm = JOptionPane.showConfirmDialog(
                rootPanel,
                "Delete \"" + activeAddress.getLabel() + "\" (" + activeAddress.getAddressId() + ")?",
                "Delete Address",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) return;

        int previousIndex = addressList.getSelectedIndex();
        try {
            facade.deleteAddress(activeAddress.getAddressId());
        } catch (UnsupportedOperationException ex) {
            JOptionPane.showMessageDialog(
                    rootPanel,
                    "AuthService returned a read-only address list. Add deleteAddress() in AuthService.",
                    "Delete Failed",
                    JOptionPane.ERROR_MESSAGE
            );
            return;
        }

        activeAddress = null;
        refreshAddresses();
        if (!listModel.isEmpty()) {
            int nextIndex = Math.max(0, Math.min(previousIndex, listModel.size() - 1));
            isSyncingList = true;
            addressList.setSelectedIndex(nextIndex);
            addressList.ensureIndexIsVisible(nextIndex);
            isSyncingList = false;
            enterViewMode(listModel.get(nextIndex));
        } else {
            enterAddMode();
        }
    }

    private void setFieldsEditable(boolean editable) {
        JTextField[] fields = {labelField, contactField, phoneField, streetField, cityField, countryField};
        for (JTextField field : fields) {
            field.setEditable(editable);
            field.setBackground(editable ? PURE_WHITE : COOL_MIST);
            field.setBorder(editable ? INPUT_DEFAULT_BORDER : INPUT_READONLY_BORDER);
        }
    }

    private void revalidateAddressPanel() {
        Container actionBar = deleteAddressBtn.getParent();
        if (actionBar != null) {
            actionBar.revalidate();
            actionBar.repaint();
        }
        Container rightActions = editAddressBtn.getParent();
        if (rightActions != null) {
            rightActions.revalidate();
            rightActions.repaint();
        }
        Container newWrap = newAddressBtn.getParent();
        if (newWrap != null) {
            newWrap.revalidate();
            newWrap.repaint();
        }
    }

    private void selectAddressById(String addressId) {
        isSyncingList = true;
        try {
            for (int i = 0; i < listModel.size(); i++) {
                if (listModel.get(i).getAddressId().equals(addressId)) {
                    addressList.setSelectedIndex(i);
                    addressList.ensureIndexIsVisible(i);
                    break;
                }
            }
        } finally {
            isSyncingList = false;
        }
    }

    private void refreshAddresses() {
        isSyncingList = true;
        try {
            listModel.clear();
            for (Address addr : facade.getCurrentUserAddresses()) {
                listModel.addElement(addr);
            }
        } finally {
            isSyncingList = false;
        }
    }

    private JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.BOLD, 11));
        label.setForeground(DEEP_NAVY);
        return label;
    }

    private JTextField createStyledTextField() {
        JTextField field = new JTextField();
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setForeground(DEEP_NAVY);
        field.setBackground(PURE_WHITE);
        field.setPreferredSize(new Dimension(0, 32));
        field.setBorder(INPUT_DEFAULT_BORDER);

        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                if (field.isEditable()) {
                    field.setBorder(INPUT_FOCUS_BORDER);
                }
            }

            @Override
            public void focusLost(FocusEvent e) {
                field.setBorder(field.isEditable() ? INPUT_DEFAULT_BORDER : INPUT_READONLY_BORDER);
            }
        });
        return field;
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
        btn.setMinimumSize(new Dimension(width, height));
        btn.setMargin(new Insets(0, 0, 0, 0));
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
        btn.setMinimumSize(new Dimension(width, height));
        btn.setMargin(new Insets(0, 0, 0, 0));
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private JButton createDangerButton(String text, int width, int height) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = getModel().isPressed() ? new Color(0x99, 0x1B, 0x1B)
                        : getModel().isRollover() ? new Color(0xB9, 0x1C, 0x1C)
                        : ERROR_RED;
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setForeground(PURE_WHITE);
        btn.setPreferredSize(new Dimension(width, height));
        btn.setMinimumSize(new Dimension(width, height));
        btn.setMargin(new Insets(0, 0, 0, 0));
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private JButton createHeaderButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btn.setForeground(PURE_WHITE);
        btn.setBackground(NAVY_HOVER);
        btn.setPreferredSize(new Dimension(78, 30));
        btn.setFocusPainted(false);
        btn.setBorder(new LineBorder(new Color(0x2B, 0x4C, 0x75), 1));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private static class AddressCellRenderer extends JPanel implements ListCellRenderer<Address> {
        private final JLabel titleLabel = new JLabel();
        private final JLabel detailLabel = new JLabel();

        public AddressCellRenderer() {
            setLayout(new BorderLayout(0, 3));
            titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
            detailLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            add(titleLabel, BorderLayout.NORTH);
            add(detailLabel, BorderLayout.SOUTH);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends Address> list, Address addr,
                                                      int index, boolean isSelected, boolean cellHasFocus) {
            titleLabel.setText(addr.getLabel() + "  (" + addr.getAddressId() + ")");
            detailLabel.setText(addr.getContactName() + " • " + addr.getStreet() + ", " + addr.getCity());

            setBackground(isSelected ? new Color(0xE0, 0xF2, 0xFE) : PURE_WHITE);
            titleLabel.setForeground(DEEP_NAVY);
            detailLabel.setForeground(SLATE_GRAY);

            setBorder(new CompoundBorder(
                    new MatteBorder(0, isSelected ? 3 : 0, 1, 0, isSelected ? ELECTRIC_CYAN : BORDER_LIGHT),
                    new EmptyBorder(10, isSelected ? 11 : 14, 10, 14)
            ));
            return this;
        }
    }

    public JPanel getRootPanel() {
        return rootPanel;
    }
}