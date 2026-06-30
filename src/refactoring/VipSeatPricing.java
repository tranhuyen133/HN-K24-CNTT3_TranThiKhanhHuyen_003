package refactoring;

public class VipSeatPricing implements SeatPricingStrategy {
    public boolean supports(String type) { return "VIP".equalsIgnoreCase(type); }
    public double priceFor(ShowTime show) { return show.getBasePrice() + 20_000; }
}
