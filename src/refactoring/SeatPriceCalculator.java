package refactoring;

import java.util.List;

public class SeatPriceCalculator {
    private final List<SeatPricingStrategy> strategies;
    private final SeatPricingStrategy fallback = new StandardSeatPricing();

    public SeatPriceCalculator(List<SeatPricingStrategy> strategies) {
        this.strategies = strategies;
    }

    public double total(ShowTime show, List<Seat> seats) {
        double sum = 0;
        for (Seat seat : seats) {
            SeatPricingStrategy s = strategies.stream()
                    .filter(st -> st.supports(seat.getType()))
                    .findFirst()
                    .orElse(fallback);
            sum += s.priceFor(show);
        }
        return sum;
    }
}
