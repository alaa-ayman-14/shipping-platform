package courier.factory;
import courier.model.Courier;
import courier.model.DeliverySpeed;
import courier.model.PricingConfig;
import courier.model.ServiceDetails;
import courier.service.CourierManagementService;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CourierFactory {
    public static List<Courier> createDefaultCouriers(){
        CourierManagementService managementService = new CourierManagementService(new ArrayList<>());
        // FedEx services
        List<ServiceDetails> fedExServices = Arrays.asList(
                new ServiceDetails(
                        "FedEx Standard",
                        DeliverySpeed.STANDARD,
                        new PricingConfig(20, 5, 0.5, 30, 10, 15, 5)
                ),
                new ServiceDetails(
                        "FedEx Express",
                        DeliverySpeed.EXPRESS,
                        new PricingConfig(20, 5, 0.5, 30, 10, 15, 5)
                )
        );

        managementService.addCourier("FedEx", fedExServices);

        // DHL services
        List<ServiceDetails> dhlServices = Arrays.asList(
                new ServiceDetails(
                        "DHL Standard",
                        DeliverySpeed.STANDARD,
                        new PricingConfig(40, 8, 0.8, 50, 15, 20, 10)
                ),
                new ServiceDetails(
                        "DHL Express",
                        DeliverySpeed.EXPRESS,
                        new PricingConfig(40, 8, 0.8, 50, 15, 20, 10)
                )
        );

        managementService.addCourier("DHL Express", dhlServices);

        // Aramex services
        List<ServiceDetails> aramexServices = Arrays.asList(
                new ServiceDetails(
                        "Aramex Standard",
                        DeliverySpeed.STANDARD,
                        new PricingConfig(30, 7, 0.6, 40, 25, 10, 8)
                ),
                new ServiceDetails(
                        "Aramex Express",
                        DeliverySpeed.EXPRESS,
                        new PricingConfig(30, 7, 0.6, 40, 25, 10, 8)
                )
        );

        managementService.addCourier("Aramex", aramexServices);

        return managementService.getAllCouriers();
    }
}
