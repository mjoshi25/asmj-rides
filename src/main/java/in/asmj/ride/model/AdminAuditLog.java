package in.asmj.ride.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;

@Document("adminAuditLogs")
public class AdminAuditLog {
    @Id private String id;
    private String actorId, actorEmail, action, targetType, targetId, details;
    private Instant createdAt = Instant.now();
    public String getId(){return id;} public void setId(String v){id=v;}
    public String getActorId(){return actorId;} public void setActorId(String v){actorId=v;}
    public String getActorEmail(){return actorEmail;} public void setActorEmail(String v){actorEmail=v;}
    public String getAction(){return action;} public void setAction(String v){action=v;}
    public String getTargetType(){return targetType;} public void setTargetType(String v){targetType=v;}
    public String getTargetId(){return targetId;} public void setTargetId(String v){targetId=v;}
    public String getDetails(){return details;} public void setDetails(String v){details=v;}
    public Instant getCreatedAt(){return createdAt;} public void setCreatedAt(Instant v){createdAt=v;}
}
