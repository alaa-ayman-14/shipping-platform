package courier.model;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Courier {
    private final String courierId;
    private final String courierName;
    private boolean active;
    private final List<CourierService> services;
    public Courier(String courierId, String courierName){
        if (courierId == null || courierId.isBlank()){
            throw new IllegalArgumentException("Courier ID is required.");
        }

        if (courierName == null || courierName.isBlank()){
            throw new IllegalArgumentException("Courier name is required.");
        }

        this.courierId = courierId;
        this.courierName = courierName;
        this.active = true;
        this.services = new ArrayList<>();
    }
    public void addService(CourierService service){
        if (service == null){
            throw new IllegalArgumentException("Service cannot be null.");
        }

        services.add(service);
    }

    public String getCourierId(){
        return courierId;
    }

    public String getCourierName(){
        return courierName;
    }

    public boolean isActive(){
        return active;
    }

    public void setActive(boolean active){
        this.active = active;
    }

    public List<CourierService> getServices(){
        return Collections.unmodifiableList(services);
    }
}
