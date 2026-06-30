package refactoring;

public interface SeatPricingStrategy {
    boolean supports(String seatType);
    double priceFor(ShowTime show);
}
