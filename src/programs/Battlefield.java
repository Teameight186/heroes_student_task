package programs;

final class Battlefield {
    static final int WIDTH = 27;
    static final int HEIGHT = 21;
    static final int DEPLOYMENT_WIDTH = 3;

    private Battlefield() {
    }

    static boolean contains(int x, int y) {
        return x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT;
    }
}
