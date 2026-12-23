package in.asmj.ride.model;

import java.time.Instant;

/** Immutable audit entry for a fare estimate, provider offer, customer agreement or approved adjustment. */
public class FareChangeEvent {
    private String type;
    private double amount;
    private String actorId;
    private String note;
    private Instant createdAt;

    public FareChangeEvent() {}
    public FareChangeEvent(String type, double amount, String actorId, String note, Instant createdAt) {
        this.type=type; this.amount=amount; this.actorId=actorId; this.note=note; this.createdAt=createdAt;
    }
    public String getType(){return type;} public void setType(String v){type=v;}
    public double getAmount(){return amount;} public void setAmount(double v){amount=v;}
    public String getActorId(){return actorId;} public void setActorId(String v){actorId=v;}
    public String getNote(){return note;} public void setNote(String v){note=v;}
    public Instant getCreatedAt(){return createdAt;} public void setCreatedAt(Instant v){createdAt=v;}
}
