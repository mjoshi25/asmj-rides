package in.asmj.ride.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;

/** Platform commission settings for future rental assessments. */
@Document("rentalCommissionConfig")
public class RentalCommissionConfig {
    @Id private String id = "default";
    private double percentage;
    private double fixedPerBooking;
    private boolean enabled;
    private Instant updatedAt = Instant.now();
    private String updatedBy;

    public String getId(){return id;} public void setId(String v){id=v;}
    public double getPercentage(){return percentage;} public void setPercentage(double v){percentage=v;}
    public double getFixedPerBooking(){return fixedPerBooking;} public void setFixedPerBooking(double v){fixedPerBooking=v;}
    public boolean isEnabled(){return enabled;} public void setEnabled(boolean v){enabled=v;}
    public Instant getUpdatedAt(){return updatedAt;} public void setUpdatedAt(Instant v){updatedAt=v;}
    public String getUpdatedBy(){return updatedBy;} public void setUpdatedBy(String v){updatedBy=v;}
}
