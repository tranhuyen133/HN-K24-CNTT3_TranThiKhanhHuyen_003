package refactoring;

public class LoyaltyPointsListener implements BookingListener {
    public void onBooked(Ticket ticket) {
        int points = (int) (ticket.getTotal() / 10_000);
        ticket.getUser().addPoints(points);
    }
}
