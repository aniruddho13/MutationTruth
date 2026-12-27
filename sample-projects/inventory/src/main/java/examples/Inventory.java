package examples;


public class Inventory {
    private int stock = 20;
    public int stock() { return stock; }
    public int price(int count) {
        if (count <= 0) throw new IllegalArgumentException();
        return count * 5;
    }
    public int discount(int count) { return count >= 10 ? 3 : 0; }
    public int sell(int count) {
        if (count > stock) throw new IllegalStateException();
        int cost = price(count) - discount(count);
        stock -= count;
        return cost;
    }
}
