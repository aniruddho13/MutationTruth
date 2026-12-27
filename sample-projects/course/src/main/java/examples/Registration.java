package examples;


public class Registration {
    private final java.util.Set<String> enrolled = new java.util.HashSet<>();
    private int credits;
    public boolean eligible(int n, boolean prerequisites, int seats) {
        return prerequisites && n > 0 && credits + n <= 18 && seats > 0;
    }
    public boolean register(String course, int n, boolean ready, int seats) {
        if (!eligible(n, ready, seats) || !enrolled.add(course)) return false;
        credits += n;
        return true;
    }
}
