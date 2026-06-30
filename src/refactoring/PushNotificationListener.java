package refactoring;

public class PushNotificationListener implements BookingListener {
    public void onBooked(Ticket ticket) {
        System.out.println("Push notification to user device: Ticket booked!");
    }
}
