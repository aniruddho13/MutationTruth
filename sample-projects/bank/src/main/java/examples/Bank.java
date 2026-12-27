package examples;


public class Bank {
    private int balance = 100;
    public int balance() { return balance; }
    private void check(int amount) {
        if (amount <= 0 || amount > 500) throw new IllegalArgumentException();
    }
    public void deposit(int n) {
        check(n);
        balance += n;
    }
    public boolean withdraw(int n) {
        check(n);
        if (balance < n) return false;
        balance -= n;
        return true;
    }
}
