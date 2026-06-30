package refactoring;

public class NoDiscount implements DiscountStrategy {
    public boolean appliesTo(String code) { return true; }
    public double apply(double total) { return total; }
}
