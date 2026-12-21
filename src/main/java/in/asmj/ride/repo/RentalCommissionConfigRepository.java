package in.asmj.ride.repo;

import in.asmj.ride.model.RentalCommissionConfig;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface RentalCommissionConfigRepository extends MongoRepository<RentalCommissionConfig,String> { }
