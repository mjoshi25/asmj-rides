package in.asmj.ride.model;
import org.springframework.data.annotation.Id;

import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;
@Document("password_reset_requests")
public class PasswordResetRequest {
 @Id public String id;

 public String email, status="REQUESTED", codeHash, tokenHash, issuedBy;
 public Instant requestedAt=Instant.now(), issuedAt, expiresAt, completedAt;
 public int attempts;
}