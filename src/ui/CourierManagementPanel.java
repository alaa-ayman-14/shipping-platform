
package ui;

import courier.model.*;
import facade.ShippingPlatformFacade;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.Collections;

public class CourierManagementPanel extends JPanel {

    private final ShippingPlatformFacade facade;

    private final Color DEEP_NAVY = new Color(0x0F, 0x29, 0x4A);
    private final Color COOL_MIST = new Color(0xF8, 0xFA, 0xFC);
    private final Color BORDER_LIGHT = new Color(0xE2, 0xE8, 0xF0);

    private final DefaultTableModel tableModel;
    private final JTable courierTable;

    public CourierManagementPanel(ShippingPlatformFacade facade) {
        this.facade = facade;

        setLayout(new BorderLayout(15, 15));
        setBackground(COOL_MIST);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        // Page title
        JLabel title = new JLabel("Courier Management");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(DEEP_NAVY);

        JLabel subtitle = new JLabel(
                "View courier companies, delivery services and pricing details."
        );
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitle.setForeground(Color.GRAY);

        JPanel header = new JPanel(new BorderLayout(0, 6));
        header.setOpaque(false);
        header.add(title, BorderLayout.NORTH);
        header.add(subtitle, BorderLayout.SOUTH);

        // Table columns
        String[] columns = {
                "Courier",
                "Status",
                "Service",
                "Speed",
                "Base Price",
                "Price / Kg",
                "Price / Km",
                "Express Fee",
                "Insurance",
                "Fragile",
                "COD",
                "Service ID",
                "Courier ID"

        };

        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        courierTable = new JTable(tableModel);
        courierTable.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        courierTable.setRowHeight(32);
        courierTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        courierTable.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        courierTable.getTableHeader().setFont(
                new Font("Segoe UI", Font.BOLD, 12)
        );
        courierTable.getTableHeader().setBackground(DEEP_NAVY);
        courierTable.getTableHeader().setForeground(Color.WHITE);
        courierTable.setGridColor(BORDER_LIGHT);

        int serviceIdColumn = courierTable.getColumnModel().getColumnIndex("Service ID");

        courierTable.getColumnModel().getColumn(serviceIdColumn).setMinWidth(0);
        courierTable.getColumnModel().getColumn(serviceIdColumn).setMaxWidth(0);
        courierTable.getColumnModel().getColumn(serviceIdColumn).setWidth(0);

        int idColumn = courierTable.getColumnModel().getColumnIndex("Courier ID");
        courierTable.getColumnModel().getColumn(idColumn).setMinWidth(0);
        courierTable.getColumnModel().getColumn(idColumn).setMaxWidth(0);
        courierTable.getColumnModel().getColumn(idColumn).setWidth(0);

        JScrollPane scrollPane = new JScrollPane(courierTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(BORDER_LIGHT));

        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(e -> refreshView());

        JButton addCourierButton = new JButton("+ Add Courier");
        addCourierButton.setFont(new Font("Segoe UI", Font.BOLD, 12));
        addCourierButton.setBackground(DEEP_NAVY);
        addCourierButton.setForeground(Color.WHITE);
        addCourierButton.setFocusPainted(false);
        addCourierButton.addActionListener(e -> showAddCourierDialog());

        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttonsPanel.setOpaque(false);
        buttonsPanel.add(refreshButton);
        buttonsPanel.add(addCourierButton);

        JPanel topRow = new JPanel(new BorderLayout());
        topRow.setOpaque(false);
        topRow.add(header, BorderLayout.WEST);
        JButton addServiceButton = new JButton("+ Add Service");
        addServiceButton.addActionListener(e -> showAddServiceDialog());
        buttonsPanel.add(addServiceButton);

        JButton updatePricingButton = new JButton("Update Pricing");

        updatePricingButton.addActionListener(e -> showUpdatePricingDialog());

        buttonsPanel.add(updatePricingButton);

        JButton toggleStatusButton = new JButton("Activate / Deactivate");
        toggleStatusButton.addActionListener(e -> showToggleStatusDialog());
        buttonsPanel.add(toggleStatusButton);
        topRow.add(buttonsPanel, BorderLayout.EAST);

        add(topRow, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);

        refreshView();
    }

    private void showAddCourierDialog() {

        JTextField courierNameField = new JTextField();
        JTextField serviceNameField = new JTextField();

        JComboBox<DeliverySpeed> speedCombo =
                new JComboBox<>(DeliverySpeed.values());

        JTextField basePriceField = new JTextField("20");
        JTextField pricePerKgField = new JTextField("5");
        JTextField pricePerKmField = new JTextField("0.5");
        JTextField expressFeeField = new JTextField("30");
        JTextField insuranceFeeField = new JTextField("10");
        JTextField fragileFeeField = new JTextField("15");
        JTextField codFeeField = new JTextField("5");

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));

        form.add(new JLabel("Courier Name:"));
        form.add(courierNameField);

        form.add(new JLabel("Service Name:"));
        form.add(serviceNameField);

        form.add(new JLabel("Delivery Speed:"));
        form.add(speedCombo);

        form.add(new JLabel("Base Price:"));
        form.add(basePriceField);

        form.add(new JLabel("Price Per Kg:"));
        form.add(pricePerKgField);

        form.add(new JLabel("Price Per Km:"));
        form.add(pricePerKmField);

        form.add(new JLabel("Express Extra Charge:"));
        form.add(expressFeeField);

        form.add(new JLabel("Insurance Fee:"));
        form.add(insuranceFeeField);

        form.add(new JLabel("Fragile Packaging Fee:"));
        form.add(fragileFeeField);

        form.add(new JLabel("Cash On Delivery Fee:"));
        form.add(codFeeField);

        int result = JOptionPane.showConfirmDialog(
                this,
                form,
                "Add New Courier",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            String courierName = courierNameField.getText().trim();
            String serviceName = serviceNameField.getText().trim();

            if (courierName.isEmpty() || serviceName.isEmpty()) {
                throw new IllegalArgumentException(
                        "Courier name and service name are required."
                );
            }

            PricingConfig config = new PricingConfig(
                    Double.parseDouble(basePriceField.getText().trim()),
                    Double.parseDouble(pricePerKgField.getText().trim()),
                    Double.parseDouble(pricePerKmField.getText().trim()),
                    Double.parseDouble(expressFeeField.getText().trim()),
                    Double.parseDouble(insuranceFeeField.getText().trim()),
                    Double.parseDouble(fragileFeeField.getText().trim()),
                    Double.parseDouble(codFeeField.getText().trim())
            );

            ServiceDetails service = new ServiceDetails(
                    serviceName,
                    (DeliverySpeed) speedCombo.getSelectedItem(),
                    config
            );

            facade.addCourier(courierName, Collections.singletonList(service));
            refreshView();

            JOptionPane.showMessageDialog(
                    this,
                    "Courier added successfully!",
                    "Success",
                    JOptionPane.INFORMATION_MESSAGE
            );

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please enter valid numeric prices.",
                    "Invalid Input",
                    JOptionPane.ERROR_MESSAGE
            );

        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Invalid Input",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void showAddServiceDialog() {

        int selectedRow = courierTable.getSelectedRow();

        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please select a courier from the table first.",
                    "No Courier Selected",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        selectedRow = courierTable.convertRowIndexToModel(selectedRow);

        int idColumn = tableModel.findColumn("Courier ID");
        String courierId = tableModel.getValueAt(selectedRow, idColumn).toString();

        JTextField serviceNameField = new JTextField();

        JComboBox<DeliverySpeed> speedCombo =
                new JComboBox<>(DeliverySpeed.values());

        JTextField basePriceField = new JTextField("20");
        JTextField pricePerKgField = new JTextField("5");
        JTextField pricePerKmField = new JTextField("0.5");
        JTextField expressFeeField = new JTextField("30");
        JTextField insuranceFeeField = new JTextField("10");
        JTextField fragileFeeField = new JTextField("15");
        JTextField codFeeField = new JTextField("5");

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));

        form.add(new JLabel("Service Name:"));
        form.add(serviceNameField);

        form.add(new JLabel("Delivery Speed:"));
        form.add(speedCombo);

        form.add(new JLabel("Base Price:"));
        form.add(basePriceField);

        form.add(new JLabel("Price Per Kg:"));
        form.add(pricePerKgField);

        form.add(new JLabel("Price Per Km:"));
        form.add(pricePerKmField);

        form.add(new JLabel("Express Extra Charge:"));
        form.add(expressFeeField);

        form.add(new JLabel("Insurance Fee:"));
        form.add(insuranceFeeField);

        form.add(new JLabel("Fragile Packaging Fee:"));
        form.add(fragileFeeField);

        form.add(new JLabel("Cash On Delivery Fee:"));
        form.add(codFeeField);

        int result = JOptionPane.showConfirmDialog(
                this,
                form,
                "Add Courier Service",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            String serviceName = serviceNameField.getText().trim();

            if (serviceName.isEmpty()) {
                throw new IllegalArgumentException("Service name is required.");
            }

            PricingConfig config = new PricingConfig(
                    Double.parseDouble(basePriceField.getText().trim()),
                    Double.parseDouble(pricePerKgField.getText().trim()),
                    Double.parseDouble(pricePerKmField.getText().trim()),
                    Double.parseDouble(expressFeeField.getText().trim()),
                    Double.parseDouble(insuranceFeeField.getText().trim()),
                    Double.parseDouble(fragileFeeField.getText().trim()),
                    Double.parseDouble(codFeeField.getText().trim())
            );

            facade.addCourierService(
                    courierId,
                    serviceName,
                    (DeliverySpeed) speedCombo.getSelectedItem(),
                    config
            );

            refreshView();

            JOptionPane.showMessageDialog(
                    this,
                    "Service added successfully!",
                    "Success",
                    JOptionPane.INFORMATION_MESSAGE
            );

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please enter valid numeric prices.",
                    "Invalid Input",
                    JOptionPane.ERROR_MESSAGE
            );

        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Invalid Input",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }


    private void showUpdatePricingDialog() {

        int selectedRow = courierTable.getSelectedRow();

        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please select a service from the table first.",
                    "No Selection",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        selectedRow = courierTable.convertRowIndexToModel(selectedRow);

        int courierIdColumn = tableModel.findColumn("Courier ID");
        int serviceIdColumn = tableModel.findColumn("Service ID");

        String courierId = tableModel.getValueAt(
                selectedRow, courierIdColumn
        ).toString();

        String serviceId = tableModel.getValueAt(
                selectedRow, serviceIdColumn
        ).toString();

        JTextField basePriceField =
                new JTextField(tableModel.getValueAt(selectedRow, 4).toString());

        JTextField pricePerKgField =
                new JTextField(tableModel.getValueAt(selectedRow, 5).toString());

        JTextField pricePerKmField =
                new JTextField(tableModel.getValueAt(selectedRow, 6).toString());

        JTextField expressFeeField =
                new JTextField(tableModel.getValueAt(selectedRow, 7).toString());

        JTextField insuranceFeeField =
                new JTextField(tableModel.getValueAt(selectedRow, 8).toString());

        JTextField fragileFeeField =
                new JTextField(tableModel.getValueAt(selectedRow, 9).toString());

        JTextField codFeeField =
                new JTextField(tableModel.getValueAt(selectedRow, 10).toString());

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 8));

        form.add(new JLabel("Base Price:"));
        form.add(basePriceField);

        form.add(new JLabel("Price Per Kg:"));
        form.add(pricePerKgField);

        form.add(new JLabel("Price Per Km:"));
        form.add(pricePerKmField);

        form.add(new JLabel("Express Extra Charge:"));
        form.add(expressFeeField);

        form.add(new JLabel("Insurance Fee:"));
        form.add(insuranceFeeField);

        form.add(new JLabel("Fragile Packaging Fee:"));
        form.add(fragileFeeField);

        form.add(new JLabel("Cash On Delivery Fee:"));
        form.add(codFeeField);

        int result = JOptionPane.showConfirmDialog(
                this,
                form,
                "Update Service Pricing",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            PricingConfig newConfig = new PricingConfig(
                    Double.parseDouble(basePriceField.getText().trim()),
                    Double.parseDouble(pricePerKgField.getText().trim()),
                    Double.parseDouble(pricePerKmField.getText().trim()),
                    Double.parseDouble(expressFeeField.getText().trim()),
                    Double.parseDouble(insuranceFeeField.getText().trim()),
                    Double.parseDouble(fragileFeeField.getText().trim()),
                    Double.parseDouble(codFeeField.getText().trim())
            );

            facade.updateCourierServicePricing(
                    courierId,
                    serviceId,
                    newConfig
            );

            refreshView();

            JOptionPane.showMessageDialog(
                    this,
                    "Pricing updated successfully!",
                    "Success",
                    JOptionPane.INFORMATION_MESSAGE
            );

        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please enter valid numeric prices.",
                    "Invalid Input",
                    JOptionPane.ERROR_MESSAGE
            );

        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Invalid Input",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }


    public void refreshView() {
        tableModel.setRowCount(0);

        for (Courier courier : facade.getAllCouriers()) {

            for (CourierService service : courier.getServices()) {

                PricingConfig config =
                        service.getPricingStrategy().getPricingConfig();

                tableModel.addRow(new Object[]{
                        courier.getCourierName(),
                        courier.isActive() ? "Active" : "Inactive",
                        service.getServiceName(),
                        service.getDeliverySpeed().name(),
                        config.getBasePrice(),
                        config.getPricePerKg(),
                        config.getPricePerKm(),
                        config.getExpressExtraCharge(),
                        config.getInsuranceFee(),
                        config.getFragilePackagingFee(),
                        config.getCashOnDeliveryFee(),
                        service.getServiceId(),
                        courier.getCourierId()
                });
            }
        }
    }

    private void showToggleStatusDialog() {
        int selectedRow = courierTable.getSelectedRow();

        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please select a courier first."
            );
            return;
        }

        String courierId = courierTable.getValueAt(
                selectedRow, courierTable.getColumnModel()
                        .getColumnIndex("Courier ID")
        ).toString();

        String status = courierTable.getValueAt(
                selectedRow, 1
        ).toString();

        boolean currentlyActive = status.equalsIgnoreCase("Active");

        String action = currentlyActive ? "deactivate" : "activate";

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to " + action + " this courier?",
                "Confirm Status Change",
                JOptionPane.YES_NO_OPTION
        );

        if (choice == JOptionPane.YES_OPTION) {
            facade.updateCourierStatus(courierId, !currentlyActive);
            refreshView();

            JOptionPane.showMessageDialog(
                    this,
                    "Courier status updated successfully."
            );
        }
    }
}
