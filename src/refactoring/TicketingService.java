package refactoring;

import java.util.List;

public class TicketingService {
    private final SeatPriceCalculator priceCalculator;
    private final DiscountResolver discountResolver;
    private final List<BookingListener> listeners;

    public TicketingService(SeatPriceCalculator priceCalculator,
                            DiscountResolver discountResolver,
                            List<BookingListener> listeners) {
        this.priceCalculator = priceCalculator;
        this.discountResolver = discountResolver;
        this.listeners = listeners;
    }

    public Ticket bookTicket(User user, ShowTime show, List<Seat> seats, String discountCode) {
        double subtotal = priceCalculator.total(show, seats);
        double total = discountResolver.apply(subtotal, discountCode);

        Ticket ticket = new Ticket(user, show, seats, total);
        listeners.forEach(l -> l.onBooked(ticket));
        return ticket;
    }
}
