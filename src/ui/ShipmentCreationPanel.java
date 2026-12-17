package ui;

import auth.Address;
import facade.ShippingPlatformFacade;
import shipments.Parcel;
import shipments.ParcelBundle;
import shipments.Shipment;
import shipments.ShipmentComponent;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.util.List;
import courier.model.Courier;
import courier.model.CourierService;
import courier.model.PricingConfig;
import courier.model.ExtraService;
import courier.model.ShipmentDetails;
import java.util.EnumSet;
import java.util.Set;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public class ShipmentCreationPanel extends JPanel {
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

    private final ShippingPlatformFacade facade;

    private final DefaultListModel<ShipmentComponent> cargoListModel = new DefaultListModel<>();
    private final JList<ShipmentComponent> cargoList = new JList<>(cargoListModel);
    private final JLabel cargoSummaryLabel = new JLabel("Total Cargo: 0 items | 0.00 kg | 0 cm³");
    private int parcelCounter = 101;
    private int bundleCounter = 501;

    private final JTextField contentsField = createStyledTextField();
    private final JTextField weightField = createStyledTextField();
    private final JTextField lengthField = createStyledTextField();
    private final JTextField widthField = createStyledTextField();
    private final JTextField heightField = createStyledTextField();
    private final JTextField bundleNameField = createStyledTextField();

    private final JComboBox<Address> senderCombo = new JComboBox<>();
    private final JComboBox<Address> recipientCombo = new JComboBox<>();
    private final JComboBox<String> courierCombo = new JComboBox<>();
    private final JComboBox<String> tierCombo = new JComboBox<>();
    private final JTextField pickupSlotField = createStyledTextField();
    private final JCheckBox insuranceCheck = new JCheckBox("Insurance (+20 EGP)");
    private final JCheckBox fragileCheck = new JCheckBox("Fragile (+15 EGP)");
    private final JCheckBox codCheck = new JCheckBox("COD (+10 EGP)");

    private final JTextArea labelOutputArea = new JTextArea();
    private final JLabel statusLabel = new JLabel("Add parcels (or group into a bundle), then build your shipment.");
    private final JTextField distanceField = createStyledTextField();
    private final JLabel estimatedCostLabel = new JLabel("Estimated Shipping Cost: -- EGP");

    public ShipmentCreationPanel(ShippingPlatformFacade facade) {
        this.facade = facade;
        estimatedCostLabel.setFont(new Font("Segoe UI", Font.BOLD, 15));
        estimatedCostLabel.setForeground(SUCCESS_GREEN);
        setLayout(new GridBagLayout());
        setBackground(COOL_MIST);
        setBorder(new EmptyBorder(20, 24, 20, 24));

        GridBagConstraints outer = new GridBagConstraints();
        outer.gridy = 0;
        outer.fill = GridBagConstraints.BOTH;
        outer.weighty = 1.0;

        outer.gridx = 0;
        outer.weightx = 0.36;
        outer.insets = new Insets(0, 0, 0, 14);
        add(buildCargoCard(), outer);

        outer.gridx = 1;
        outer.weightx = 0.32;
        outer.insets = new Insets(0, 0, 0, 14);
        add(buildShipmentBuilderCard(), outer);

        outer.gridx = 2;
        outer.weightx = 0.32;
        outer.insets = new Insets(0, 0, 0, 0);
        add(buildOutputCard(), outer);

        pickupSlotField.setText("2026-12-21 11:00");
        courierCombo.addActionListener(e -> loadServicesForSelectedCourier());

        tierCombo.addActionListener(e -> {
            updateAddonLabels();
            updateEstimatedCost();
        });

        insuranceCheck.addActionListener(e -> updateEstimatedCost());
        fragileCheck.addActionListener(e -> updateEstimatedCost());
        codCheck.addActionListener(e -> updateEstimatedCost());
        distanceField.getDocument().addDocumentListener(new DocumentListener() {

            @Override
            public void insertUpdate(DocumentEvent e) {
                updateEstimatedCost();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updateEstimatedCost();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updateEstimatedCost();
            }
        });
        refreshView();
    }

    public void refreshView() {
        Address prevSender = (Address) senderCombo.getSelectedItem();
        Address prevRecipient = (Address) recipientCombo.getSelectedItem();

        senderCombo.removeAllItems();
        recipientCombo.removeAllItems();

        List<Address> addresses = facade.getCurrentUserAddresses();
        for (Address addr : addresses) {
            senderCombo.addItem(addr);
            recipientCombo.addItem(addr);
        }

        if (prevSender != null) senderCombo.setSelectedItem(prevSender);
        if (prevRecipient != null) {
            recipientCombo.setSelectedItem(prevRecipient);
        } else if (addresses.size() > 1) {
            recipientCombo.setSelectedIndex(1);
        }
        updateCargoTotals();
        loadCouriers();
    }

    private void loadCouriers() {
        courierCombo.removeAllItems();

        List<Courier> couriers = facade.getAllCouriers();

        for (Courier courier : couriers) {
            if (courier.isActive()) {
                courierCombo.addItem(courier.getCourierName());
            }
        }

        if (courierCombo.getItemCount() == 0) {
            tierCombo.removeAllItems();
            setStatus("No active courier companies available.", ERROR_RED);
            return;
        }

        courierCombo.setSelectedIndex(0);
    }

    private void loadServicesForSelectedCourier() {
        tierCombo.removeAllItems();

        String selectedCourier = (String) courierCombo.getSelectedItem();

        if (selectedCourier == null) {
            return;
        }

        List<Courier> couriers = facade.getAllCouriers();

        for (Courier courier : couriers) {
            if (courier.isActive()
                    && courier.getCourierName().equals(selectedCourier)) {

                for (CourierService service : courier.getServices()) {
                    tierCombo.addItem(service.getServiceName());
                }

                break;
            }
        }

        if (tierCombo.getItemCount() == 0) {
            setStatus("No services available for this courier.", ERROR_RED);
        } else {
            tierCombo.setSelectedIndex(0);
        }
    }

    private CourierService getSelectedCourierService() {
        String courierName = (String) courierCombo.getSelectedItem();
        String serviceName = (String) tierCombo.getSelectedItem();

        if (courierName == null || serviceName == null) {
            return null;
        }

        for (Courier courier : facade.getAllCouriers()) {
            if (courier.isActive()
                    && courier.getCourierName().equals(courierName)) {

                for (CourierService service : courier.getServices()) {
                    if (service.getServiceName().equals(serviceName)) {
                        return service;
                    }
                }
            }
        }

        return null;
    }

    private void updateAddonLabels() {
        CourierService service = getSelectedCourierService();

        if (service == null) {
            insuranceCheck.setText("Insurance");
            fragileCheck.setText("Fragile Packaging");
            codCheck.setText("Cash on Delivery");
            return;
        }

        PricingConfig config =
                service.getPricingStrategy().getPricingConfig();

        insuranceCheck.setText(String.format(
                "Insurance (+%.2f EGP)",
                config.getInsuranceFee()
        ));

        fragileCheck.setText(String.format(
                "Fragile Packaging (+%.2f EGP)",
                config.getFragilePackagingFee()
        ));

        codCheck.setText(String.format(
                "Cash on Delivery (+%.2f EGP)",
                config.getCashOnDeliveryFee()
        ));
    }

    private void updateEstimatedCost() {
        CourierService service = getSelectedCourierService();

        if (service == null || cargoListModel.isEmpty()) {
            estimatedCostLabel.setText("Estimated Shipping Cost: -- EGP");
            return;
        }

        // Calculate total cargo weight
        double totalWeight = 0;

        for (int i = 0; i < cargoListModel.size(); i++) {
            totalWeight += cargoListModel.getElementAt(i).getWeightKg();
        }

        // Validate distance
        double distance;

        try {
            distance = Double.parseDouble(distanceField.getText().trim());

            if (distance <= 0) {
                estimatedCostLabel.setText("Estimated Shipping Cost: -- EGP");
                return;
            }

        } catch (NumberFormatException ex) {
            estimatedCostLabel.setText("Estimated Shipping Cost: -- EGP");
            return;
        }

        // Collect selected extra services
        Set<ExtraService> extras = EnumSet.noneOf(ExtraService.class);

        if (insuranceCheck.isSelected()) {
            extras.add(ExtraService.INSURANCE);
        }

        if (fragileCheck.isSelected()) {
            extras.add(ExtraService.FRAGILE_PACKAGING);
        }

        if (codCheck.isSelected()) {
            extras.add(ExtraService.CASH_ON_DELIVERY);
        }

        // Calculate estimated price
        ShipmentDetails details = new ShipmentDetails(
                totalWeight,
                distance,
                service.getDeliverySpeed(),
                extras
        );

        double estimatedCost =
                service.getPricingStrategy().calculatePrice(details);

        estimatedCostLabel.setText(String.format(
                "Estimated Shipping Cost: %.2f EGP",
                estimatedCost
        ));
    }

    private JPanel buildCargoCard() {
        JPanel card = createCardPanel();
        card.setLayout(new BorderLayout(0, 10));

        JLabel title = new JLabel("1. Cargo & Consolidation (Composite)");
        title.setFont(new Font("Segoe UI", Font.BOLD, 15));
        title.setForeground(DEEP_NAVY);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 4;
        gbc.insets = new Insets(0, 0, 3, 0);
        form.add(createFieldLabel("Parcel Contents"), gbc);

        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 8, 0);
        form.add(contentsField, gbc);

        gbc.gridwidth = 1;
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 3, 6);
        gbc.gridx = 0; form.add(createFieldLabel("Weight (kg)"), gbc);
        gbc.gridx = 1; form.add(createFieldLabel("L (cm)"), gbc);
        gbc.gridx = 2; form.add(createFieldLabel("W (cm)"), gbc);
        gbc.insets = new Insets(0, 0, 3, 0);
        gbc.gridx = 3; form.add(createFieldLabel("H (cm)"), gbc);

        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 8, 6);
        gbc.gridx = 0; form.add(weightField, gbc);
        gbc.gridx = 1; form.add(lengthField, gbc);
        gbc.gridx = 2; form.add(widthField, gbc);
        gbc.insets = new Insets(0, 0, 8, 0);
        gbc.gridx = 3; form.add(heightField, gbc);

        JButton addParcelBtn = createPrimaryButton("+ Add Parcel", 0, 32);
        addParcelBtn.addActionListener(e -> handleAddParcel());
        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 4;
        gbc.insets = new Insets(0, 0, 6, 0);
        form.add(addParcelBtn, gbc);

        JPanel topWrapper = new JPanel(new BorderLayout(0, 8));
        topWrapper.setOpaque(false);
        topWrapper.add(title, BorderLayout.NORTH);
        topWrapper.add(form, BorderLayout.CENTER);

        cargoList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        cargoList.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        cargoList.setForeground(DEEP_NAVY);
        JScrollPane listScroll = new JScrollPane(cargoList);
        listScroll.setBorder(new LineBorder(BORDER_LIGHT, 1));

        JPanel bottomPanel = new JPanel(new GridBagLayout());
        bottomPanel.setOpaque(false);
        GridBagConstraints bg = new GridBagConstraints();
        bg.fill = GridBagConstraints.HORIZONTAL;
        bg.weightx = 1.0;

        cargoSummaryLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        cargoSummaryLabel.setForeground(DEEP_NAVY);
        bg.gridx = 0; bg.gridy = 0; bg.gridwidth = 2;
        bg.insets = new Insets(2, 0, 6, 0);
        bottomPanel.add(cargoSummaryLabel, bg);

        bg.gridy = 1; bg.gridwidth = 1; bg.weightx = 0.65;
        bg.insets = new Insets(0, 0, 6, 6);
        bundleNameField.setToolTipText("Bundle name (e.g. Fragile Box)");
        bottomPanel.add(bundleNameField, bg);

        JButton bundleBtn = createSecondaryButton("Bundle Selected", 0, 32);
        bundleBtn.addActionListener(e -> handleBundleSelected());
        bg.gridx = 1; bg.weightx = 0.35;
        bg.insets = new Insets(0, 0, 6, 0);
        bottomPanel.add(bundleBtn, bg);

        JButton removeBtn = createSecondaryButton("Remove Selected", 0, 30);
        removeBtn.addActionListener(e -> {
            List<ShipmentComponent> selected = cargoList.getSelectedValuesList();
            for (ShipmentComponent comp : selected) {
                cargoListModel.removeElement(comp);
            }
            updateCargoTotals();
        });
        bg.gridx = 0; bg.gridy = 2; bg.gridwidth = 2;
        bg.insets = new Insets(0, 0, 0, 0);
        bottomPanel.add(removeBtn, bg);

        card.add(topWrapper, BorderLayout.NORTH);
        card.add(listScroll, BorderLayout.CENTER);
        card.add(bottomPanel, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildShipmentBuilderCard() {
        JPanel card = createCardPanel();
        card.setLayout(new GridBagLayout());

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        int row = 0;
        JLabel title = new JLabel("2. Shipment Details (Builder)");
        title.setFont(new Font("Segoe UI", Font.BOLD, 15));
        title.setForeground(DEEP_NAVY);
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 10, 0);
        card.add(title, gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 3, 0);
        card.add(createFieldLabel("Sender Address"), gbc);
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 8, 0);
        styleComboBox(senderCombo);
        card.add(senderCombo, gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 3, 0);
        card.add(createFieldLabel("Recipient Address"), gbc);
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 8, 0);
        styleComboBox(recipientCombo);
        card.add(recipientCombo, gbc);

        JPanel courierRow = new JPanel(new GridBagLayout());
        courierRow.setOpaque(false);
        GridBagConstraints cr = new GridBagConstraints();
        cr.gridy = 0; cr.fill = GridBagConstraints.HORIZONTAL; cr.weightx = 0.5;
        cr.gridx = 0; cr.insets = new Insets(0, 0, 3, 6);
        courierRow.add(createFieldLabel("Carrier"), cr);
        cr.gridx = 1; cr.insets = new Insets(0, 0, 3, 0);
        courierRow.add(createFieldLabel("Service Tier"), cr);

        cr.gridy = 1;
        styleComboBox(courierCombo);
        styleComboBox(tierCombo);
        cr.gridx = 0; cr.insets = new Insets(0, 0, 0, 6);
        courierRow.add(courierCombo, cr);
        cr.gridx = 1; cr.insets = new Insets(0, 0, 0, 0);
        courierRow.add(tierCombo, cr);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 8, 0);
        card.add(courierRow, gbc);

        // Distance Field
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 3, 0);
        card.add(createFieldLabel("Distance (km)"), gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 8, 0);
        card.add(distanceField, gbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 3, 0);
        card.add(createFieldLabel("Pickup Slot (YYYY-MM-DD HH:mm)"), gbc);
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 10, 0);
        card.add(pickupSlotField, gbc);

        JPanel addonsPanel = new JPanel(new GridLayout(3, 1, 0, 4));
        addonsPanel.setOpaque(false);
        styleCheckBox(insuranceCheck);
        styleCheckBox(fragileCheck);
        styleCheckBox(codCheck);
        addonsPanel.add(insuranceCheck);
        addonsPanel.add(fragileCheck);
        addonsPanel.add(codCheck);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 12, 0);
        card.add(addonsPanel, gbc);

        // Estimated Shipping Cost
        gbc.gridy = row++;
        gbc.insets = new Insets(4, 0, 12, 0);
        card.add(estimatedCostLabel, gbc);

        JButton buildBtn = createPrimaryButton("Build & Book Shipment", 0, 38);
        buildBtn.addActionListener(e -> handleBuildShipment());
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 8, 0);
        card.add(buildBtn, gbc);

        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLabel.setForeground(SLATE_GRAY);
        gbc.gridy = row;
        gbc.weighty = 1.0;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.insets = new Insets(0, 0, 0, 0);
        card.add(statusLabel, gbc);

        return card;
    }

    private JPanel buildOutputCard() {
        JPanel card = createCardPanel();
        card.setLayout(new BorderLayout(0, 10));

        JLabel title = new JLabel("3. Generated Shipping Label");
        title.setFont(new Font("Segoe UI", Font.BOLD, 15));
        title.setForeground(DEEP_NAVY);

        labelOutputArea.setEditable(false);
        labelOutputArea.setFont(new Font("Consolas", Font.PLAIN, 11));
        labelOutputArea.setForeground(DEEP_NAVY);
        labelOutputArea.setBackground(COOL_MIST);
        labelOutputArea.setBorder(new EmptyBorder(10, 10, 10, 10));
        labelOutputArea.setText("No shipment built yet.\n\n1. Add parcels on the left.\n2. Select sender & recipient.\n3. Click 'Build & Book Shipment'.");

        JScrollPane scrollPane = new JScrollPane(labelOutputArea);
        scrollPane.setBorder(new LineBorder(BORDER_LIGHT, 1));

        card.add(title, BorderLayout.NORTH);
        card.add(scrollPane, BorderLayout.CENTER);
        return card;
    }


    private void handleAddParcel() {
        try {
            String contents = contentsField.getText().trim();
            double weight = Double.parseDouble(weightField.getText().trim());
            double l = Double.parseDouble(lengthField.getText().trim());
            double w = Double.parseDouble(widthField.getText().trim());
            double h = Double.parseDouble(heightField.getText().trim());

            String id = "PCL-" + (parcelCounter++);
            Parcel parcel = new Parcel(id, contents, weight, l, w, h);
            cargoListModel.addElement(parcel);

            contentsField.setText("");
            weightField.setText("");
            lengthField.setText("");
            widthField.setText("");
            heightField.setText("");
            updateCargoTotals();
            setStatus("Added " + id + " to cargo list.", SUCCESS_GREEN);
        } catch (NumberFormatException ex) {
            setStatus("Enter valid positive numbers for weight and dimensions.", ERROR_RED);
        } catch (IllegalArgumentException ex) {
            setStatus(ex.getMessage(), ERROR_RED);
        }
    }

    private void handleBundleSelected() {
        List<ShipmentComponent> selected = cargoList.getSelectedValuesList();
        if (selected.size() < 2) {
            setStatus("Hold Ctrl and select at least 2 items to bundle.", ERROR_RED);
            return;
        }
        String name = bundleNameField.getText().trim();
        if (name.isEmpty()) name = "Consolidated Bundle";

        ParcelBundle bundle = new ParcelBundle("BND-" + (bundleCounter++), name);
        for (ShipmentComponent comp : selected) {
            bundle.add(comp);
            cargoListModel.removeElement(comp);
        }
        cargoListModel.addElement(bundle);
        bundleNameField.setText("");
        updateCargoTotals();
        setStatus("Created " + bundle.getId() + " (" + bundle.getItemCount() + " items).", SUCCESS_GREEN);
    }


    private void handleBuildShipment() {
        if (cargoListModel.isEmpty()) {
            setStatus("Add at least one parcel before building a shipment.", ERROR_RED);
            return;
        }

        Address sender = (Address) senderCombo.getSelectedItem();
        Address recipient = (Address) recipientCombo.getSelectedItem();

        if (sender == null || recipient == null) {
            setStatus("Add addresses in 'Address Book' first.", ERROR_RED);
            return;
        }

        // Validate distance
        double distance;

        try {
            distance = Double.parseDouble(distanceField.getText().trim());

            if (distance <= 0) {
                setStatus("Distance must be greater than zero.", ERROR_RED);
                return;
            }

        } catch (NumberFormatException ex) {
            setStatus("Please enter a valid distance in kilometers.", ERROR_RED);
            return;
        }

        // Validate courier and service selection
        if (courierCombo.getSelectedItem() == null
                || tierCombo.getSelectedItem() == null) {
            setStatus("Please select a carrier and service tier.", ERROR_RED);
            return;
        }

        ShipmentComponent finalCargo;

        if (cargoListModel.size() == 1) {
            finalCargo = cargoListModel.getElementAt(0);
        } else {
            ParcelBundle masterBundle =
                    new ParcelBundle("BND-" + (bundleCounter++),
                            "Master Shipment Bundle");

            for (int i = 0; i < cargoListModel.size(); i++) {
                masterBundle.add(cargoListModel.getElementAt(i));
            }

            finalCargo = masterBundle;
        }

        try {
            Shipment shipment = facade.createShipment(
                    sender,
                    recipient,
                    finalCargo,
                    (String) courierCombo.getSelectedItem(),
                    (String) tierCombo.getSelectedItem(),
                    distance,
                    pickupSlotField.getText().trim(),
                    insuranceCheck.isSelected(),
                    fragileCheck.isSelected(),
                    codCheck.isSelected()
            );

            labelOutputArea.setText(shipment.generateShippingLabel());
            labelOutputArea.setCaretPosition(0);

            cargoListModel.clear();
            updateCargoTotals();

            setStatus(
                    "Shipment " + shipment.getShipmentId()
                            + " booked successfully!",
                    SUCCESS_GREEN
            );

        } catch (IllegalStateException | IllegalArgumentException
                 | SecurityException ex) {
            setStatus(ex.getMessage(), ERROR_RED);
        }
    }


    private void updateCargoTotals() {
        double totalWeight = 0;
        double totalVolume = 0;
        int totalItems = 0;
        for (int i = 0; i < cargoListModel.size(); i++) {
            ShipmentComponent comp = cargoListModel.getElementAt(i);
            totalWeight += comp.getWeightKg();
            totalVolume += comp.getVolumeCm3();
            totalItems += comp.getItemCount();
        }
        cargoSummaryLabel.setText(String.format("Total Cargo: %d item(s) | %.2f kg | %.0f cm³",
                totalItems, totalWeight, totalVolume));
        updateEstimatedCost();
    }

    private void setStatus(String message, Color color) {
        statusLabel.setForeground(color);
        statusLabel.setText("<html><body style='width: 230px;'>" + message + "</body></html>");
    }


    private JPanel createCardPanel() {
        JPanel card = new JPanel();
        card.setBackground(PURE_WHITE);
        card.setBorder(new CompoundBorder(
                new LineBorder(BORDER_LIGHT, 1),
                new EmptyBorder(18, 20, 18, 20)
        ));
        return card;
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

        Border defaultBorder = new CompoundBorder(
                new LineBorder(BORDER_INPUT, 1),
                new EmptyBorder(4, 9, 4, 9)
        );
        Border focusBorder = new CompoundBorder(
                new LineBorder(ELECTRIC_CYAN, 2),
                new EmptyBorder(3, 8, 3, 8)
        );
        field.setBorder(defaultBorder);
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) { field.setBorder(focusBorder); }
            @Override
            public void focusLost(FocusEvent e) { field.setBorder(defaultBorder); }
        });
        return field;
    }

    private void styleComboBox(JComboBox<?> combo) {
        combo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        combo.setForeground(DEEP_NAVY);
        combo.setBackground(PURE_WHITE);
        combo.setPreferredSize(new Dimension(0, 32));
    }

    private void styleCheckBox(JCheckBox box) {
        box.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        box.setForeground(DEEP_NAVY);
        box.setOpaque(false);
        box.setFocusPainted(false);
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