package courier.repository;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import courier.model.Courier;
import courier.model.CourierService;
import courier.model.DeliverySpeed;
import courier.model.PricingConfig;
import courier.strategy.PricingStrategy;
import courier.strategy.StandardPricingStrategy;
import courier.strategy.ExpressPricingStrategy;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class JsonCourierRepository implements CourierRepository {

    private final Gson gson;
    private final Path filePath;

    public JsonCourierRepository() {
        this.filePath = Path.of("data", "couriers.json");

        this.gson = new GsonBuilder()
                .setPrettyPrinting()
                .create();
    }

    @Override
    public void saveAll(List<Courier> couriers) {

        List<CourierData> courierDataList = new ArrayList<>();

        for (Courier courier : couriers) {
            courierDataList.add(toCourierData(courier));
        }

        try {
            Files.createDirectories(filePath.getParent());

            String json = gson.toJson(courierDataList);

            Files.writeString(filePath, json);

        } catch (IOException e) {
            throw new RuntimeException("Failed to save couriers.", e);
        }
    }

    @Override
    public List<Courier> loadAll() {

        if (!Files.exists(filePath)) {
            return new ArrayList<>();
        }

        try {
            String json = Files.readString(filePath);

            if (json.isBlank()) {
                return new ArrayList<>();
            }

            Type listType = new TypeToken<List<CourierData>>() {}.getType();

            List<CourierData> dataList = gson.fromJson(json, listType);

            if (dataList == null) {
                return new ArrayList<>();
            }

            List<Courier> couriers = new ArrayList<>();

            for (CourierData data : dataList) {
                couriers.add(toCourier(data));
            }

            return couriers;

        } catch (IOException e) {
            throw new RuntimeException("Failed to load couriers.", e);
        }
    }

    private CourierData toCourierData(Courier courier) {

        List<CourierData.ServiceData> services = new ArrayList<>();

        for (CourierService service : courier.getServices()) {

            PricingConfig config = getPricingConfig(
                    service.getPricingStrategy()
            );

            CourierData.PricingConfigData configData =
                    new CourierData.PricingConfigData(
                            config.getBasePrice(),
                            config.getPricePerKg(),
                            config.getPricePerKm(),
                            config.getExpressExtraCharge(),
                            config.getInsuranceFee(),
                            config.getFragilePackagingFee(),
                            config.getCashOnDeliveryFee()
                    );

            services.add(
                    new CourierData.ServiceData(
                            service.getServiceId(),
                            service.getServiceName(),
                            service.getDeliverySpeed(),
                            configData
                    )
            );
        }

        return new CourierData(
                courier.getCourierId(),
                courier.getCourierName(),
                courier.isActive(),
                services
        );
    }

    private Courier toCourier(CourierData data) {

        Courier courier = new Courier(
                data.getCourierId(),
                data.getCourierName()
        );

        courier.setActive(data.isActive());

        for (CourierData.ServiceData serviceData : data.getServices()) {

            CourierData.PricingConfigData configData =
                    serviceData.getPricingConfig();

            PricingConfig config = new PricingConfig(
                    configData.getBasePrice(),
                    configData.getPricePerKg(),
                    configData.getPricePerKm(),
                    configData.getExpressExtraCharge(),
                    configData.getInsuranceFee(),
                    configData.getFragilePackagingFee(),
                    configData.getCashOnDeliveryFee()
            );

            PricingStrategy strategy;

            if (serviceData.getDeliverySpeed() == DeliverySpeed.STANDARD) {
                strategy = new StandardPricingStrategy(config);
            } else {
                strategy = new ExpressPricingStrategy(config);
            }

            CourierService service = new CourierService(
                    serviceData.getServiceId(),
                    serviceData.getServiceName(),
                    serviceData.getDeliverySpeed(),
                    strategy
            );

            courier.addService(service);
        }

        return courier;
    }

    private PricingConfig getPricingConfig(PricingStrategy strategy) {

        if (strategy instanceof StandardPricingStrategy) {
            return ((StandardPricingStrategy) strategy).getPricingConfig();
        }

        if (strategy instanceof ExpressPricingStrategy) {
            return ((ExpressPricingStrategy) strategy).getPricingConfig();
        }

        throw new IllegalArgumentException(
                "Unsupported pricing strategy."
        );
    }
}
