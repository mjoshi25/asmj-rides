package in.asmj.ride.service;

import in.asmj.ride.model.FareRule;
import in.asmj.ride.repo.FareRuleRepository;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RentalFareServiceTest {
    private RentalFareService service(double base,double perKm,double minimum,double included) {
        FareRule rule = new FareRule(); rule.setRentalBaseFare(base); rule.setRentalPerKm(perKm);
        rule.setRentalMinimumFare(minimum); rule.setRentalIncludedKm(included);
        FareRuleRepository repository = mock(FareRuleRepository.class);
        when(repository.findById("default")).thenReturn(Optional.of(rule));
        return new RentalFareService(repository);
    }
    @Test void estimateUsesBaseFareAndPerKilometreRate() { assertEquals(2100.0,service(300,15,300,0).estimate(120),0.001); }
    @Test void finalFareReconcilesAgreedQuoteAgainstActualOdometerDistance() {
        RentalFareService fares=service(300,15,300,0);double base=fares.baseComponentForAgreedQuote(2100,120);
        assertEquals(2700.0,fares.finalFare(base,160,15,0,300),0.001);
    }
    @Test void includedKilometresAreNotChargedTwice() {
        RentalFareService fares=service(500,10,500,50);assertEquals(1000.0,fares.estimate(100),0.001);
        assertEquals(1250.0,fares.finalFare(500,125,10,50,500),0.001);
    }
}
