package in.asmj.ride.service;

import in.asmj.ride.model.FareRule;
import in.asmj.ride.repo.FareRuleRepository;
import org.springframework.stereotype.Service;

@Service
public class RentalFareService {
    private final FareRuleRepository rules;
    public RentalFareService(FareRuleRepository rules){this.rules=rules;}
    private FareRule current(){return rules.findById("default").orElseGet(FareRule::new);}
    public double estimate(double km){FareRule f=current();return round(Math.max(f.getRentalMinimumFare(),f.getRentalBaseFare()+Math.max(0,km-f.getRentalIncludedKm())*f.getRentalPerKm()));}
    public double baseFare(){return current().getRentalBaseFare();}
    public double ratePerKm(){return current().getRentalPerKm();}
    public double includedKm(){return current().getRentalIncludedKm();}
    public double minimumFare(){return current().getRentalMinimumFare();}
    public double baseComponentForAgreedQuote(double agreedQuote,double estimatedKm){FareRule f=current();return agreedQuote-Math.max(0,estimatedKm-f.getRentalIncludedKm())*f.getRentalPerKm();}
    public double finalFare(double baseComponent,double actualKm,double rate,double included,double minimumSnapshot){return round(Math.max(minimumSnapshot,baseComponent+Math.max(0,actualKm-included)*rate));}
    private double round(double v){return Math.round(v*100.0)/100.0;}
}
