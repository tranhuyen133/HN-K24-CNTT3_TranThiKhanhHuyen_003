package refactoring;

public interface DiscountStrategy {
    boolean appliesTo(String code);
    double apply(double total);
}
