package returns;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Domain model representing a shipping claim (Damaged Parcel, Lost Shipment, or Late Delivery)
 * associated with an existing {@link shipments.Shipment}.
 */
public class Claim {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final String claimId;
    private final String shipmentId;
    private final String trackingNumber;
    private final String submittedByUserId;
    private final String submittedByName;
    private final ClaimType claimType;
    private final String description;
    private final LocalDateTime submissionDate;

    private ClaimStatus status;
    private String resolutionDetails;
    private String reviewedBy;
    private LocalDateTime resolvedAt;
    private double compensationAmount;

    public Claim(
            String claimId,
            String shipmentId,
            String trackingNumber,
            String submittedByUserId,
            String submittedByName,
            ClaimType claimType,
            String description,
            LocalDateTime submissionDate
    ) {
        this.claimId = claimId;
        this.shipmentId = shipmentId;
        this.trackingNumber = trackingNumber;
        this.submittedByUserId = submittedByUserId;
        this.submittedByName = submittedByName;
        this.claimType = claimType;
        this.description = description;
        this.submissionDate = (submissionDate != null) ? submissionDate : LocalDateTime.now();
        this.status = ClaimStatus.SUBMITTED;
    }

    public String getClaimId() { return claimId; }
    public String getShipmentId() { return shipmentId; }
    public String getTrackingNumber() { return trackingNumber; }
    public String getSubmittedByUserId() { return submittedByUserId; }
    public String getSubmittedByName() { return submittedByName; }
    public ClaimType getClaimType() { return claimType; }
    public String getDescription() { return description; }
    public LocalDateTime getSubmissionDate() { return submissionDate; }
    public ClaimStatus getStatus() { return status; }
    public void setStatus(ClaimStatus status) { this.status = status; }
    public String getResolutionDetails() { return resolutionDetails; }
    public void setResolutionDetails(String resolutionDetails) { this.resolutionDetails = resolutionDetails; }
    public String getReviewedBy() { return reviewedBy; }
    public void setReviewedBy(String reviewedBy) { this.reviewedBy = reviewedBy; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }
    public double getCompensationAmount() { return compensationAmount; }
    public void setCompensationAmount(double compensationAmount) { this.compensationAmount = compensationAmount; }

    public String getFormattedSubmissionDate() {
        return submissionDate.format(FMT);
    }

    @Override
    public String toString() {
        return claimId + " [" + shipmentId + "] | " + claimType + " | " + status;
    }
}
