package courier.repository;
import courier.model.Courier;
import java.util.List;

public interface CourierRepository {
    void saveAll(List<Courier> couriers);
    List<Courier> loadAll();
}
