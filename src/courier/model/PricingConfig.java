package courier.model;

public class PricingConfig {
    private final double basePrice;
    private final double pricePerKg;
    private final double pricePerKm;
    private final double expressExtraCharge;
    private final double insuranceFee;
    private final double fragilePackagingFee;
    private final double cashOnDeliveryFee;

    public PricingConfig(double basePrice,double pricePerKg,double pricePerKm,double expressExtraCharge,double insuranceFee,double fragilePackagingFee,double cashOnDeliveryFee){
        if (basePrice < 0 || pricePerKg < 0 || pricePerKm < 0 || expressExtraCharge < 0 || insuranceFee < 0 || fragilePackagingFee < 0 || cashOnDeliveryFee < 0){
            throw new IllegalArgumentException("Prices cannot be negative.");
        }

        this.basePrice = basePrice;
        this.pricePerKg = pricePerKg;
        this.pricePerKm = pricePerKm;
        this.expressExtraCharge = expressExtraCharge;
        this.insuranceFee = insuranceFee;
        this.fragilePackagingFee = fragilePackagingFee;
        this.cashOnDeliveryFee = cashOnDeliveryFee;
    }

    public double getBasePrice(){
        return basePrice;
    }

    public double getPricePerKg(){
        return pricePerKg;
    }

    public double getPricePerKm(){
        return pricePerKm;
    }

    public double getExpressExtraCharge(){
        return expressExtraCharge;
    }

    public double getInsuranceFee(){
        return insuranceFee;
    }

    public double getFragilePackagingFee(){
        return fragilePackagingFee;
    }

    public double getCashOnDeliveryFee(){
        return cashOnDeliveryFee;
    }
}
