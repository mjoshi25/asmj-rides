package in.asmj.ride.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;
import java.time.LocalDateTime;

/** Separate rental lifecycle; legacy RideBooking records are not migrated or overwritten. */
@Document("rentalBookings")
public class RentalBooking {
    @Id private String id;
    private String customerId;
    private String vehicleId;
    private String vehicleOwnerId;
    private String managingAgentId;
    private String bookingAcceptedById;
    private String bookingAcceptedByRole; // VEHICLE_OWNER or TRAVEL_AGENT
    private String rentalMode = "WITH_DRIVER"; // WITH_DRIVER or SELF_DRIVE
    private String rentalType; // HOURLY, DAILY, LOCAL, OUTSTATION, ONE_WAY, ROUND_TRIP, LONG_TERM, COMMERCIAL
    private LocalDateTime pickupAt;
    private LocalDateTime returnAt;
    private String pickupAddress;
    private String dropAddress;
    private String status = "REQUESTED";
    private String paymentStatus = "PENDING";
    private String voucherId, voucherCode;
    private double discountAmount;
    private double providerDiscountAmount;
    private double originalQuotedAmount;
    private double estimatedAmount;
    private double quotedAmount;
    private double finalAmount;
    private Double invoiceGrossFare, invoiceAppliedDiscount;
    private double securityDeposit;
    // Commission is snapshotted once by Admin after provider-confirmed payment.
    private double commissionRate, commissionFixedAmount, commissionAmount;
    private String commissionStatus = "NOT_ASSESSED", commissionPaymentReference, commissionNote;
    private Instant commissionAssessedAt, commissionCollectedAt;
    private String commissionAssessedById, commissionCollectedById;
    private String assignedDriverId, assignedVehicleId, assignedDriverName, assignedVehicleNumber;
    private Double startKm, endKm;
    private Double estimatedDistanceKm, actualDistanceKm;
    private double agreedPerKmRate, includedKmSnapshot, minimumFareSnapshot, fareBaseComponent;
    private String routeDistanceSource;
    private Instant journeyStartedAt, journeyCompletedAt;
    private String invoiceNumber, invoiceStatus = "NOT_ISSUED";
    private String paymentMethod, paymentReference, paymentProofUrl, paymentNote, providerPaymentInstructions; private UploadedAsset paymentProof;
    private Instant paymentReportedAt, paymentVerifiedAt;
    private String paymentVerifiedById, paymentDisputeReason; private java.util.List<PaymentStatusEvent> paymentStatusHistory=new java.util.ArrayList<>();
    private String reviewStatus = "NOT_REVIEWED";
    private Instant createdAt = Instant.now();
    private Instant updatedAt = Instant.now();

    public String getId(){return id;} public void setId(String v){id=v;}
    public String getCustomerId(){return customerId;} public void setCustomerId(String v){customerId=v;}
    public String getVehicleId(){return vehicleId;} public void setVehicleId(String v){vehicleId=v;}
    public String getVehicleOwnerId(){return vehicleOwnerId;} public void setVehicleOwnerId(String v){vehicleOwnerId=v;}
    public String getManagingAgentId(){return managingAgentId;} public void setManagingAgentId(String v){managingAgentId=v;}
    public String getBookingAcceptedById(){return bookingAcceptedById;} public void setBookingAcceptedById(String v){bookingAcceptedById=v;}
    public String getBookingAcceptedByRole(){return bookingAcceptedByRole;} public void setBookingAcceptedByRole(String v){bookingAcceptedByRole=v;}
    public String getRentalMode(){return rentalMode;} public void setRentalMode(String v){rentalMode=v;}
    public String getRentalType(){return rentalType;} public void setRentalType(String v){rentalType=v;}
    public LocalDateTime getPickupAt(){return pickupAt;} public void setPickupAt(LocalDateTime v){pickupAt=v;}
    public LocalDateTime getReturnAt(){return returnAt;} public void setReturnAt(LocalDateTime v){returnAt=v;}
    public String getPickupAddress(){return pickupAddress;} public void setPickupAddress(String v){pickupAddress=v;}
    public String getDropAddress(){return dropAddress;} public void setDropAddress(String v){dropAddress=v;}
    public String getStatus(){return status;} public void setStatus(String v){status=v;updatedAt=Instant.now();}
    public String getPaymentStatus(){return paymentStatus;} public void setPaymentStatus(String v){paymentStatus=v;} public java.util.List<PaymentStatusEvent> getPaymentStatusHistory(){return paymentStatusHistory;} public void setPaymentStatusHistory(java.util.List<PaymentStatusEvent> v){paymentStatusHistory=v==null?new java.util.ArrayList<>():v;} public void addPaymentStatusEvent(String from,String to,String actor,String note){if(paymentStatusHistory==null)paymentStatusHistory=new java.util.ArrayList<>();paymentStatusHistory.add(new PaymentStatusEvent(from,to,actor,note));}
    public String getVoucherId(){return voucherId;} public void setVoucherId(String v){voucherId=v;}
    public String getVoucherCode(){return voucherCode;} public void setVoucherCode(String v){voucherCode=v;}
    public double getProviderDiscountAmount(){return providerDiscountAmount;} public void setProviderDiscountAmount(double v){providerDiscountAmount=v;}
    public double getDiscountAmount(){return discountAmount;} public void setDiscountAmount(double v){discountAmount=v;}
    public double getOriginalQuotedAmount(){return originalQuotedAmount;} public void setOriginalQuotedAmount(double v){originalQuotedAmount=v;}
    public double getEstimatedAmount(){return estimatedAmount;} public void setEstimatedAmount(double v){estimatedAmount=v;}
    public double getQuotedAmount(){return quotedAmount;} public void setQuotedAmount(double v){quotedAmount=v;}
    public Double getInvoiceGrossFare(){return invoiceGrossFare;} public void setInvoiceGrossFare(Double v){invoiceGrossFare=v;}
    public Double getInvoiceAppliedDiscount(){return invoiceAppliedDiscount;} public void setInvoiceAppliedDiscount(Double v){invoiceAppliedDiscount=v;}
    public double getFinalAmount(){return finalAmount;} public void setFinalAmount(double v){finalAmount=v;}
    public double getSecurityDeposit(){return securityDeposit;} public void setSecurityDeposit(double v){securityDeposit=v;}
    public double getCommissionRate(){return commissionRate;} public void setCommissionRate(double v){commissionRate=v;}
    public double getCommissionFixedAmount(){return commissionFixedAmount;} public void setCommissionFixedAmount(double v){commissionFixedAmount=v;}
    public double getCommissionAmount(){return commissionAmount;} public void setCommissionAmount(double v){commissionAmount=v;}
    public String getCommissionStatus(){return commissionStatus;} public void setCommissionStatus(String v){commissionStatus=v;}
    public String getCommissionPaymentReference(){return commissionPaymentReference;} public void setCommissionPaymentReference(String v){commissionPaymentReference=v;}
    public String getCommissionNote(){return commissionNote;} public void setCommissionNote(String v){commissionNote=v;}
    public Instant getCommissionAssessedAt(){return commissionAssessedAt;} public void setCommissionAssessedAt(Instant v){commissionAssessedAt=v;}
    public Instant getCommissionCollectedAt(){return commissionCollectedAt;} public void setCommissionCollectedAt(Instant v){commissionCollectedAt=v;}
    public String getCommissionAssessedById(){return commissionAssessedById;} public void setCommissionAssessedById(String v){commissionAssessedById=v;}
    public String getCommissionCollectedById(){return commissionCollectedById;} public void setCommissionCollectedById(String v){commissionCollectedById=v;}
    public String getAssignedDriverId(){return assignedDriverId;} public void setAssignedDriverId(String v){assignedDriverId=v;}
    public String getAssignedVehicleId(){return assignedVehicleId;} public void setAssignedVehicleId(String v){assignedVehicleId=v;}
    public String getAssignedDriverName(){return assignedDriverName;} public void setAssignedDriverName(String v){assignedDriverName=v;}
    public String getAssignedVehicleNumber(){return assignedVehicleNumber;} public void setAssignedVehicleNumber(String v){assignedVehicleNumber=v;}
    public Double getEstimatedDistanceKm(){return estimatedDistanceKm;} public void setEstimatedDistanceKm(Double v){estimatedDistanceKm=v;}
    public Double getActualDistanceKm(){return actualDistanceKm;} public void setActualDistanceKm(Double v){actualDistanceKm=v;}
    public double getAgreedPerKmRate(){return agreedPerKmRate;} public void setAgreedPerKmRate(double v){agreedPerKmRate=v;}
    public double getIncludedKmSnapshot(){return includedKmSnapshot;} public void setIncludedKmSnapshot(double v){includedKmSnapshot=v;}
    public double getMinimumFareSnapshot(){return minimumFareSnapshot;} public void setMinimumFareSnapshot(double v){minimumFareSnapshot=v;}
    public double getFareBaseComponent(){return fareBaseComponent;} public void setFareBaseComponent(double v){fareBaseComponent=v;}
    public String getRouteDistanceSource(){return routeDistanceSource;} public void setRouteDistanceSource(String v){routeDistanceSource=v;}
    public Double getStartKm(){return startKm;} public void setStartKm(Double v){startKm=v;}
    public Double getEndKm(){return endKm;} public void setEndKm(Double v){endKm=v;}
    public Instant getJourneyStartedAt(){return journeyStartedAt;} public void setJourneyStartedAt(Instant v){journeyStartedAt=v;}
    public Instant getJourneyCompletedAt(){return journeyCompletedAt;} public void setJourneyCompletedAt(Instant v){journeyCompletedAt=v;}
    public String getInvoiceNumber(){return invoiceNumber;} public void setInvoiceNumber(String v){invoiceNumber=v;}
    public String getInvoiceStatus(){return invoiceStatus;} public void setInvoiceStatus(String v){invoiceStatus=v;}
    public String getPaymentMethod(){return paymentMethod;} public void setPaymentMethod(String v){paymentMethod=v;}
    public String getPaymentReference(){return paymentReference;} public void setPaymentReference(String v){paymentReference=v;}
    public String getPaymentProofUrl(){return paymentProofUrl;} public void setPaymentProofUrl(String v){paymentProofUrl=v;} public UploadedAsset getPaymentProof(){return paymentProof;} public void setPaymentProof(UploadedAsset v){paymentProof=v;}
    public String getPaymentNote(){return paymentNote;} public void setPaymentNote(String v){paymentNote=v;}
    public String getProviderPaymentInstructions(){return providerPaymentInstructions;} public void setProviderPaymentInstructions(String v){providerPaymentInstructions=v;}
    public Instant getPaymentReportedAt(){return paymentReportedAt;} public void setPaymentReportedAt(Instant v){paymentReportedAt=v;}
    public Instant getPaymentVerifiedAt(){return paymentVerifiedAt;} public void setPaymentVerifiedAt(Instant v){paymentVerifiedAt=v;}
    public String getPaymentVerifiedById(){return paymentVerifiedById;} public void setPaymentVerifiedById(String v){paymentVerifiedById=v;}
    public String getPaymentDisputeReason(){return paymentDisputeReason;} public void setPaymentDisputeReason(String v){paymentDisputeReason=v;}
    public String getReviewStatus(){return reviewStatus;} public void setReviewStatus(String v){reviewStatus=v;}
    public Instant getCreatedAt(){return createdAt;} public void setCreatedAt(Instant v){createdAt=v;}
    public Instant getUpdatedAt(){return updatedAt;} public void setUpdatedAt(Instant v){updatedAt=v;}
}
