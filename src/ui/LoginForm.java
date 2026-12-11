package ui;

import auth.Role;
import auth.User;
import facade.ShippingPlatformFacade;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.font.TextAttribute;
import java.util.Map;
import java.awt.geom.Path2D;

public class LoginForm {
    // Trust & Precision Palette
    private static final Color DEEP_NAVY = new Color(0x0F, 0x29, 0x4A);
    private static final Color NAVY_HOVER = new Color(0x18, 0x3B, 0x66);
    private static final Color ELECTRIC_CYAN = new Color(0x00, 0xA8, 0xE8);
    private static final Color LINK_CYAN = new Color(0x00, 0x86, 0xBD);
    private static final Color SLATE_GRAY = new Color(0x47, 0x55, 0x69);
    private static final Color COOL_MIST = new Color(0xF8, 0xFA, 0xFC);
    private static final Color PURE_WHITE = Color.WHITE;
    private static final Color BORDER_LIGHT = new Color(0xE2, 0xE8, 0xF0);
    private static final Color BORDER_INPUT = new Color(0xCB, 0xD5, 0xE1);
    private static final Color ERROR_RED = new Color(0xDC, 0x26, 0x26);
    private static final Color SUCCESS_GREEN = new Color(0x15, 0x80, 0x3D);

    private final JPanel rootPanel;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cardContainer = new JPanel(cardLayout);

    // Sign In fields
    private JTextField loginEmailField;
    private JPasswordField loginPasswordField;
    private JLabel loginStatusLabel;

    // Register fields
    private JTextField regNameField;
    private JTextField regEmailField;
    private JComboBox<Role> regRoleCombo;
    private JPasswordField regPasswordField;
    private JPasswordField regConfirmPasswordField;
    private JLabel regStatusLabel;

    public LoginForm(ShippingPlatformFacade facade, Runnable onLoginSuccess) {
        rootPanel = new JPanel(new BorderLayout());
        rootPanel.setBackground(COOL_MIST);

        rootPanel.add(buildBrandSidebar(), BorderLayout.WEST);

        cardContainer.setBackground(COOL_MIST);
        cardContainer.add(buildLoginCard(facade, onLoginSuccess), "LOGIN");
        cardContainer.add(buildRegisterCard(facade), "REGISTER");

        rootPanel.add(cardContainer, BorderLayout.CENTER);
        cardLayout.show(cardContainer, "LOGIN");
    }

    private JPanel buildBrandSidebar() {
        JPanel sidebar = new JPanel(new GridBagLayout());
        sidebar.setBackground(DEEP_NAVY);
        sidebar.setPreferredSize(new Dimension(275, 0));

        JPanel lockup = new JPanel();
        lockup.setLayout(new BoxLayout(lockup, BoxLayout.Y_AXIS));
        lockup.setOpaque(false);

        // 1. Winged "C" Parcel Emblem (146 x 68)
        JPanel emblem = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

                // Left Winged "C" (Pure White)
                Path2D.Double wingedC = new Path2D.Double();
                wingedC.moveTo(6, 2);
                wingedC.lineTo(76, 2);
                wingedC.lineTo(85, 20);          // Parallel top-right bevel
                wingedC.lineTo(46, 20);          // Inner top of C
                wingedC.lineTo(46, 48);          // Inner spine of C
                wingedC.lineTo(85, 48);          // Inner bottom of C
                wingedC.lineTo(76, 66);          // Parallel bottom-right bevel
                wingedC.lineTo(42, 66);
                wingedC.quadTo(30, 66, 30, 54);  // Bottom wing tip curve
                wingedC.lineTo(30, 51);
                wingedC.lineTo(34, 51);
                wingedC.lineTo(34, 45);
                wingedC.lineTo(28, 45);
                wingedC.quadTo(16, 45, 16, 33);  // Middle wing tip curve
                wingedC.lineTo(16, 27);
                wingedC.lineTo(24, 27);
                wingedC.lineTo(24, 20);
                wingedC.lineTo(18, 20);
                wingedC.quadTo(6, 20, 6, 8);     // Top wing tip curve
                wingedC.closePath();

                g2.setColor(PURE_WHITE);
                g2.fill(wingedC);

                // Right parcel cube — top facet (Electric Cyan)
                Path2D.Double topFacet = new Path2D.Double();
                topFacet.moveTo(90, 2);
                topFacet.lineTo(124, 2);
                topFacet.lineTo(140, 34);
                topFacet.lineTo(106, 34);
                topFacet.closePath();

                g2.setColor(ELECTRIC_CYAN);
                g2.fill(topFacet);

                // Right parcel cube — bottom facet (Pure White)
                Path2D.Double bottomFacet = new Path2D.Double();
                bottomFacet.moveTo(106, 34);
                bottomFacet.lineTo(140, 34);
                bottomFacet.lineTo(124, 66);
                bottomFacet.lineTo(90, 66);
                bottomFacet.closePath();

                g2.setColor(PURE_WHITE);
                g2.fill(bottomFacet);

                g2.dispose();
            }
        };
        emblem.setOpaque(false);
        emblem.setPreferredSize(new Dimension(146, 68));
        emblem.setMaximumSize(new Dimension(146, 68));
        emblem.setAlignmentX(Component.CENTER_ALIGNMENT);

        // 2. Tracked Uppercase Wordmark
        Font titleFont = new Font("Segoe UI", Font.BOLD, 26)
                .deriveFont(Map.of(TextAttribute.TRACKING, 0.14));
        JLabel titleLabel = new JLabel("CARTAGE", SwingConstants.CENTER);
        titleLabel.setForeground(PURE_WHITE);
        titleLabel.setFont(titleFont);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        // 3. Wide-Tracked Subtitle
        Font subFont = new Font("Segoe UI", Font.PLAIN, 12)
                .deriveFont(Map.of(TextAttribute.TRACKING, 0.36));
        JLabel subLabel = new JLabel("DELIVERY", SwingConstants.CENTER);
        subLabel.setForeground(new Color(0xCB, 0xD5, 0xE1));
        subLabel.setFont(subFont);
        subLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        lockup.add(emblem);
        lockup.add(Box.createVerticalStrut(16));
        lockup.add(titleLabel);
        lockup.add(Box.createVerticalStrut(4));
        lockup.add(subLabel);

        sidebar.add(lockup);
        return sidebar;
    }

    private JPanel buildLoginCard(ShippingPlatformFacade facade, Runnable onLoginSuccess) {
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setBackground(COOL_MIST);

        JPanel card = createSurfaceCard(470);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        int row = 0;
        JLabel heading = new JLabel("Sign in");
        heading.setFont(new Font("Segoe UI", Font.BOLD, 22));
        heading.setForeground(DEEP_NAVY);
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 4, 0);
        card.add(heading, gbc);

        JLabel sub = new JLabel("Enter your credentials to access your workspace.");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        sub.setForeground(SLATE_GRAY);
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 22, 0);
        card.add(sub, gbc);

        // Email
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 5, 0);
        card.add(createFieldLabel("Email address"), gbc);

        loginEmailField = createStyledTextField();
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 14, 0);
        card.add(loginEmailField, gbc);

        // Password
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 5, 0);
        card.add(createFieldLabel("Password"), gbc);

        loginPasswordField = createStyledPasswordField();
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 10, 0);
        card.add(loginPasswordField, gbc);

        // Status feedback
        loginStatusLabel = new JLabel(" ");
        loginStatusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 12, 0);
        card.add(loginStatusLabel, gbc);

        // Sign In CTA
        JButton signInBtn = createPrimaryButton("Sign In");
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 20, 0);
        card.add(signInBtn, gbc);

        // Switch to Register
        gbc.gridy = row;
        gbc.insets = new Insets(0, 0, 0, 0);
        card.add(createSwitchRow("Don't have an account?", "Sign up", () -> {
            clearRegisterForm();
            cardLayout.show(cardContainer, "REGISTER");
        }), gbc);

        Runnable submitLogin = () -> {
            String email = loginEmailField.getText().trim();
            String password = new String(loginPasswordField.getPassword());

            if (email.isEmpty() || password.isEmpty()) {
                setStatus(loginStatusLabel, "Please enter both email and password.", ERROR_RED);
                return;
            }

            User user = facade.login(email, password);
            if (user != null) {
                loginStatusLabel.setText(" ");
                onLoginSuccess.run();
            } else {
                setStatus(loginStatusLabel, "Incorrect email or password.", ERROR_RED);
            }
        };

        signInBtn.addActionListener(e -> submitLogin.run());
        loginPasswordField.addActionListener(e -> submitLogin.run());

        wrapper.add(card);
        return wrapper;
    }

    private JPanel buildRegisterCard(ShippingPlatformFacade facade) {
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setBackground(COOL_MIST);

        JPanel card = createSurfaceCard(490);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        int row = 0;
        JLabel heading = new JLabel("Create an account");
        heading.setFont(new Font("Segoe UI", Font.BOLD, 21));
        heading.setForeground(DEEP_NAVY);
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 4, 0);
        card.add(heading, gbc);

        JLabel sub = new JLabel("Register a merchant, dispatcher, or customer profile.");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        sub.setForeground(SLATE_GRAY);
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 14, 0);
        card.add(sub, gbc);

        // Full Name
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 4, 0);
        card.add(createFieldLabel("Full name"), gbc);

        regNameField = createStyledTextField();
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 10, 0);
        card.add(regNameField, gbc);

        // Email + Role row
        JPanel emailRoleRow = new JPanel(new GridBagLayout());
        emailRoleRow.setOpaque(false);
        GridBagConstraints subGbc = new GridBagConstraints();
        subGbc.gridy = 0;
        subGbc.fill = GridBagConstraints.HORIZONTAL;

        subGbc.gridx = 0;
        subGbc.weightx = 0.65;
        subGbc.insets = new Insets(0, 0, 4, 10);
        emailRoleRow.add(createFieldLabel("Email address"), subGbc);

        subGbc.gridx = 1;
        subGbc.weightx = 0.35;
        subGbc.insets = new Insets(0, 0, 4, 0);
        emailRoleRow.add(createFieldLabel("Role"), subGbc);

        regEmailField = createStyledTextField();
        regRoleCombo = createStyledComboBox(Role.values());

        subGbc.gridy = 1;
        subGbc.gridx = 0;
        subGbc.weightx = 0.65;
        subGbc.insets = new Insets(0, 0, 0, 10);
        emailRoleRow.add(regEmailField, subGbc);

        subGbc.gridx = 1;
        subGbc.weightx = 0.35;
        subGbc.insets = new Insets(0, 0, 0, 0);
        emailRoleRow.add(regRoleCombo, subGbc);

        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 10, 0);
        card.add(emailRoleRow, gbc);

        // Password
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 4, 0);
        card.add(createFieldLabel("Password"), gbc);

        regPasswordField = createStyledPasswordField();
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 3, 0);
        card.add(regPasswordField, gbc);

        JLabel ruleHint = new JLabel("At least 6 characters, including a letter and a number.");
        ruleHint.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        ruleHint.setForeground(SLATE_GRAY);
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 10, 0);
        card.add(ruleHint, gbc);

        // Confirm Password
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 4, 0);
        card.add(createFieldLabel("Confirm password"), gbc);

        regConfirmPasswordField = createStyledPasswordField();
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 8, 0);
        card.add(regConfirmPasswordField, gbc);

        // Validation message
        regStatusLabel = new JLabel(" ");
        regStatusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 10, 0);
        card.add(regStatusLabel, gbc);

        // Create Account CTA
        JButton createAccountBtn = createPrimaryButton("Create Account");
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 14, 0);
        card.add(createAccountBtn, gbc);

        // Switch to Login
        gbc.gridy = row;
        gbc.insets = new Insets(0, 0, 0, 0);
        card.add(createSwitchRow("Already have an account?", "Sign in", () -> {
            loginStatusLabel.setText(" ");
            cardLayout.show(cardContainer, "LOGIN");
        }), gbc);

        Runnable submitRegister = () -> {
            String name = regNameField.getText().trim();
            String email = regEmailField.getText().trim();
            String password = new String(regPasswordField.getPassword());
            String confirm = new String(regConfirmPasswordField.getPassword());
            Role role = (Role) regRoleCombo.getSelectedItem();

            String validationError = validateRegistration(name, email, password, confirm);
            if (validationError != null) {
                setStatus(regStatusLabel, validationError, ERROR_RED);
                return;
            }

            try {
                facade.register(name, email, password, role);
                loginEmailField.setText(email);
                loginPasswordField.setText("");
                setStatus(loginStatusLabel, "Account created. Sign in to continue.", SUCCESS_GREEN);
                cardLayout.show(cardContainer, "LOGIN");
            } catch (IllegalArgumentException ex) {
                setStatus(regStatusLabel, ex.getMessage(), ERROR_RED);
            }
        };

        createAccountBtn.addActionListener(e -> submitRegister.run());
        regConfirmPasswordField.addActionListener(e -> submitRegister.run());

        wrapper.add(card);
        return wrapper;
    }

    private String validateRegistration(String name, String email, String password, String confirm) {
        if (name.length() < 2) {
            return "Full name must be at least 2 characters.";
        }
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            return "Enter a valid email address.";
        }
        if (password.length() < 6 || !password.matches(".*[a-zA-Z].*") || !password.matches(".*\\d.*")) {
            return "Password must be 6+ characters with at least one letter and one number.";
        }
        if (!password.equals(confirm)) {
            return "Passwords do not match.";
        }
        return null;
    }

    private void clearRegisterForm() {
        regNameField.setText("");
        regEmailField.setText("");
        regPasswordField.setText("");
        regConfirmPasswordField.setText("");
        regRoleCombo.setSelectedIndex(0);
        regStatusLabel.setText(" ");
    }

    private void setStatus(JLabel label, String text, Color color) {
        label.setForeground(color);
        label.setText(text);
    }

    private JPanel createSurfaceCard(int height) {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(PURE_WHITE);
        card.setPreferredSize(new Dimension(420, height));
        card.setBorder(new CompoundBorder(
                new LineBorder(BORDER_LIGHT, 1),
                new EmptyBorder(26, 32, 24, 32)
        ));
        return card;
    }

    private JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.BOLD, 12));
        label.setForeground(DEEP_NAVY);
        return label;
    }

    private JTextField createStyledTextField() {
        JTextField field = new JTextField();
        styleInput(field);
        return field;
    }

    private JPasswordField createStyledPasswordField() {
        JPasswordField field = new JPasswordField();
        styleInput(field);
        return field;
    }

    private void styleInput(JComponent field) {
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setForeground(DEEP_NAVY);
        field.setBackground(PURE_WHITE);
        field.setPreferredSize(new Dimension(0, 36));

        Border defaultBorder = new CompoundBorder(
                new LineBorder(BORDER_INPUT, 1),
                new EmptyBorder(6, 10, 6, 10)
        );
        Border focusBorder = new CompoundBorder(
                new LineBorder(ELECTRIC_CYAN, 2),
                new EmptyBorder(5, 9, 5, 9)
        );
        field.setBorder(defaultBorder);

        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                field.setBorder(focusBorder);
            }

            @Override
            public void focusLost(FocusEvent e) {
                field.setBorder(defaultBorder);
            }
        });
    }

    private <T> JComboBox<T> createStyledComboBox(T[] items) {
        JComboBox<T> combo = new JComboBox<>(items);
        combo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        combo.setForeground(DEEP_NAVY);
        combo.setBackground(PURE_WHITE);
        combo.setPreferredSize(new Dimension(0, 36));
        combo.setBorder(new LineBorder(BORDER_INPUT, 1));
        combo.setFocusable(false);
        return combo;
    }

    private JButton createPrimaryButton(String text) {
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
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setForeground(PURE_WHITE);
        btn.setPreferredSize(new Dimension(0, 38));
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private JPanel createSwitchRow(String promptText, String linkText, Runnable onClick) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
        row.setOpaque(false);

        JLabel prompt = new JLabel(promptText);
        prompt.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        prompt.setForeground(SLATE_GRAY);

        JLabel link = new JLabel(linkText);
        link.setFont(new Font("Segoe UI", Font.BOLD, 12));
        link.setForeground(LINK_CYAN);
        link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        link.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                onClick.run();
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                link.setText("<html><u>" + linkText + "</u></html>");
            }

            @Override
            public void mouseExited(MouseEvent e) {
                link.setText(linkText);
            }
        });

        row.add(prompt);
        row.add(link);
        return row;
    }

    public JPanel getRootPanel() {
        return rootPanel;
    }
}