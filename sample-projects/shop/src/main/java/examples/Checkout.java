package examples;


public class Checkout {
    public int price(int units) {
        if (units < 0) throw new IllegalArgumentException();
        return units * 20;
    }
    public int delivery(int total) { return total >= 100 ? 0 : 5; }
    public boolean eligible(int total, String code) {
        return total >= 60 && "SAVE".equals(code);
    }
    public int total(int units, String code) {
        int base = price(units);
        return base + delivery(base) - (eligible(base, code) ? 10 : 0);
    }
}
