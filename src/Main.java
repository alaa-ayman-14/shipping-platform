import facade.ShippingPlatformFacade;
import ui.DashboardForm;
import ui.LoginForm;

import javax.swing.*;
// import courier.model.DeliverySpeed;
// import courier.model.ServiceDetails;

// import java.util.List;

public class Main {
    private static JFrame frame;
    private static ShippingPlatformFacade facade;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            facade = new ShippingPlatformFacade();
            frame = new JFrame("Cartage");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(1160, 680);
            frame.setLocationRelativeTo(null);

            showLogin();
            frame.setVisible(true);
        });
    }

    private static void showLogin() {
        LoginForm loginForm = new LoginForm(facade, Main::showDashboard);
        frame.setContentPane(loginForm.getRootPanel());
        frame.revalidate();
        frame.repaint();
    }

    private static void showDashboard() {
        DashboardForm dashboardForm = new DashboardForm(facade, Main::showLogin);
        frame.setContentPane(dashboardForm.getRootPanel());
        frame.revalidate();
        frame.repaint();
    }
}