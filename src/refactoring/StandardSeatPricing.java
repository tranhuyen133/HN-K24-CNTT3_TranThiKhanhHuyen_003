package refactoring;

public class StandardSeatPricing implements SeatPricingStrategy {
    public boolean supports(String type) { return "STANDARD".equalsIgnoreCase(type); }
    public double priceFor(ShowTime show) { return show.getBasePrice(); }
}
