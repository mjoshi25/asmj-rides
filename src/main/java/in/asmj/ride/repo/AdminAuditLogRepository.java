package in.asmj.ride.repo;

import in.asmj.ride.model.AdminAuditLog;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface AdminAuditLogRepository extends MongoRepository<AdminAuditLog,String> {
    List<AdminAuditLog> findTop100ByOrderByCreatedAtDesc();
    List<AdminAuditLog> findTop50ByTargetIdOrderByCreatedAtDesc(String targetId);
}
