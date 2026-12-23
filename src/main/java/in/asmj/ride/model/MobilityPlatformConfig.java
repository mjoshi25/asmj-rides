package in.asmj.ride.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/** Platform-wide defaults for the new on-demand mobility service. */
@Document("mobility_platform_config")
public class MobilityPlatformConfig {
    @Id private String id = "default";
    /** CITY is the selected rollout policy; ServiceCity records determine enabled cities. */
    private String serviceCoverageMode = "CITY";
    /** BOTH enables driver self-acceptance and owner/fleet assignment paths. */
    private String tripAssignmentMode = "BOTH";
    /** CATEGORY means commission is resolved from category-specific rates. */
    private String commissionPolicy = "CATEGORY";
    private double defaultCategoryCommissionPercent = 10.0;
    private Map<String, Double> categoryCommissionPercent = new LinkedHashMap<>();
    private boolean passengerServiceEnabled = true;
    private boolean goodsServiceEnabled = true;
    /** Sequential dispatch: one provider invitation is active at a time. */
    private boolean sequentialProviderDispatchEnabled = true;
    /** Minutes available to the currently invited provider. */
    private int providerActionWindowMinutes = 30;
    /** Maximum lifetime of a customer search, independent of provider action window. */
    private int customerSearchTimeoutMinutes = 30;
    /** Maximum straight-line distance from pickup for an eligible provider. */
    private double pickupRadiusKm = 15.0;
    /** Location freshness and precision requirements for dispatch. */
    private int maxDriverLocationAgeSeconds = 120;
    private double maxDriverGpsAccuracyMeters = 100.0;
    /** Fixed fare remains the launch default; negotiation requires explicit Admin enablement. */
    private String fareMode = "FIXED";
    private boolean fareNegotiationEnabled = false;
    private Instant updatedAt = Instant.now();

    public MobilityPlatformConfig() {
        categoryCommissionPercent.put("BIKE", 10.0);
        categoryCommissionPercent.put("AUTO", 10.0);
        categoryCommissionPercent.put("CAR", 10.0);
        categoryCommissionPercent.put("SUV", 10.0);
        categoryCommissionPercent.put("VAN", 10.0);
        categoryCommissionPercent.put("BUS", 10.0);
        categoryCommissionPercent.put("PICKUP", 10.0);
        categoryCommissionPercent.put("MINI_TRUCK", 10.0);
        categoryCommissionPercent.put("TRUCK", 10.0);
        categoryCommissionPercent.put("HEAVY_TRUCK", 10.0);
    }

    public String getId(){return id;} public void setId(String v){id=v;}
    public String getServiceCoverageMode(){return serviceCoverageMode;} public void setServiceCoverageMode(String v){serviceCoverageMode=v;touch();}
    public String getTripAssignmentMode(){return tripAssignmentMode;} public void setTripAssignmentMode(String v){tripAssignmentMode=v;touch();}
    public String getCommissionPolicy(){return commissionPolicy;} public void setCommissionPolicy(String v){commissionPolicy=v;touch();}
    public double getDefaultCategoryCommissionPercent(){return defaultCategoryCommissionPercent;} public void setDefaultCategoryCommissionPercent(double v){defaultCategoryCommissionPercent=v;touch();}
    public Map<String,Double> getCategoryCommissionPercent(){return categoryCommissionPercent;} public void setCategoryCommissionPercent(Map<String,Double> v){categoryCommissionPercent=v==null?new LinkedHashMap<>():new LinkedHashMap<>(v);touch();}
    public boolean isPassengerServiceEnabled(){return passengerServiceEnabled;} public void setPassengerServiceEnabled(boolean v){passengerServiceEnabled=v;touch();}
    public boolean isGoodsServiceEnabled(){return goodsServiceEnabled;} public void setGoodsServiceEnabled(boolean v){goodsServiceEnabled=v;touch();}
    public boolean isSequentialProviderDispatchEnabled(){return sequentialProviderDispatchEnabled;} public void setSequentialProviderDispatchEnabled(boolean v){sequentialProviderDispatchEnabled=v;touch();}
    public int getProviderActionWindowMinutes(){return providerActionWindowMinutes;} public void setProviderActionWindowMinutes(int v){providerActionWindowMinutes=v;touch();}
    public int getCustomerSearchTimeoutMinutes(){return customerSearchTimeoutMinutes;} public void setCustomerSearchTimeoutMinutes(int v){customerSearchTimeoutMinutes=v;touch();}
    public double getPickupRadiusKm(){return pickupRadiusKm;} public void setPickupRadiusKm(double v){pickupRadiusKm=v;touch();}
    public int getMaxDriverLocationAgeSeconds(){return maxDriverLocationAgeSeconds;} public void setMaxDriverLocationAgeSeconds(int v){maxDriverLocationAgeSeconds=v;touch();}
    public double getMaxDriverGpsAccuracyMeters(){return maxDriverGpsAccuracyMeters;} public void setMaxDriverGpsAccuracyMeters(double v){maxDriverGpsAccuracyMeters=v;touch();}
    public String getFareMode(){return fareMode;} public void setFareMode(String v){fareMode=(v==null||v.isBlank()?"FIXED":v.trim().toUpperCase());touch();}
    public boolean isFareNegotiationEnabled(){return fareNegotiationEnabled;} public void setFareNegotiationEnabled(boolean v){fareNegotiationEnabled=v;touch();}
    public Instant getUpdatedAt(){return updatedAt;} public void touch(){updatedAt=Instant.now();}

    public double commissionFor(String category) {
        if (category == null) return defaultCategoryCommissionPercent;
        return categoryCommissionPercent.getOrDefault(category.trim().toUpperCase(), defaultCategoryCommissionPercent);
    }
}
