package returns;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Domain model representing a customer or merchant return request tied to an existing {@link shipments.Shipment}
 * and optionally linked to a reverse {@link dispatch.PickupRequest}.
 */
public class ReturnRequest {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final String returnId;
    private final String shipmentId;
    private final String trackingNumber;
    private final String courierName;
    private final String requestedByUserId;
    private final String requestedByName;
    private final ReturnReason reason;
    private final String comments;
    private final LocalDateTime requestDate;

    private ReturnStatus status;
    private String reviewedBy;
    private String resolutionNotes;
    private String returnPickupId;

    public ReturnRequest(
            String returnId,
            String shipmentId,
            String trackingNumber,
            String courierName,
            String requestedByUserId,
            String requestedByName,
            ReturnReason reason,
            String comments,
            LocalDateTime requestDate
    ) {
        this.returnId = returnId;
        this.shipmentId = shipmentId;
        this.trackingNumber = trackingNumber;
        this.courierName = courierName;
        this.requestedByUserId = requestedByUserId;
        this.requestedByName = requestedByName;
        this.reason = reason;
        this.comments = comments;
        this.requestDate = (requestDate != null) ? requestDate : LocalDateTime.now();
        this.status = ReturnStatus.REQUESTED;
    }

    public String getReturnId() { return returnId; }
    public String getShipmentId() { return shipmentId; }
    public String getTrackingNumber() { return trackingNumber; }
    public String getCourierName() { return courierName; }
    public String getRequestedByUserId() { return requestedByUserId; }
    public String getRequestedByName() { return requestedByName; }
    public ReturnReason getReason() { return reason; }
    public String getComments() { return comments; }
    public LocalDateTime getRequestDate() { return requestDate; }
    public ReturnStatus getStatus() { return status; }
    public void setStatus(ReturnStatus status) { this.status = status; }
    public String getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(String reviewedBy) { this.reviewedBy = reviewedBy; }
    public String getResolutionNotes() { return resolutionNotes; }
    public void setResolutionNotes(String resolutionNotes) { this.resolutionNotes = resolutionNotes; }
    public String getReturnPickupId() { return returnPickupId; }
    public void setReturnPickupId(String returnPickupId) { this.returnPickupId = returnPickupId; }

    public String getFormattedDate() {
        return requestDate.format(FMT);
    }

    @Override
    public String toString() {
        return returnId + " [" + shipmentId + "] | " + reason + " | " + status;
    }
}
