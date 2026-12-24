package in.asmj.ride.repo;
import in.asmj.ride.model.PasswordResetRequest;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
public interface PasswordResetRequestRepository extends MongoRepository<PasswordResetRequest,String>{
 List<PasswordResetRequest> findAllByOrderByRequestedAtDesc();
}