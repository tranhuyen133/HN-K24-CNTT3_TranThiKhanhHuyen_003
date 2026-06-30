package refactoring;

public class SweetboxSeatPricing implements SeatPricingStrategy {
    public boolean supports(String type) { return "SWEETBOX".equalsIgnoreCase(type); }
    public double priceFor(ShowTime show) { return show.getBasePrice() + 50_000; }
}
