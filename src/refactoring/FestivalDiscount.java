package refactoring;

public class FestivalDiscount implements DiscountStrategy {
    public boolean appliesTo(String code) { return "FESTIVAL".equals(code); }
    public double apply(double total) { return Math.max(0, total - 40_000); }
}
