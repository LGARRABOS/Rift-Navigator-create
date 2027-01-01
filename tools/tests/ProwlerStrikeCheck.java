package team.useless.therift.dimension.entity;

public final class ProwlerStrikeCheck {
    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        require(ProwlerStrike.contains(0, 2.95, .3, 0), "reach includes player body edge near sword range");
        require(!ProwlerStrike.contains(0, 3.1, .3, 0), "retreat beyond reach dodges");
        require(!ProwlerStrike.contains(0, -1, .3, 0), "no hit behind body");
        require(!ProwlerStrike.contains(1.8, 0, .3, 0), "side dodge escapes cone");
        require(ProwlerStrike.contains(1, 1.5, .3, 0), "moderate strafe still inside sweep");
        require(ProwlerStrike.contains(-2.95, 0, .3, 90), "cone rotates with committed facing");
        require(!ProwlerStrike.contains(0, 2, .3, 90), "old facing does not hit after turn");
        require(ProwlerStrike.contains(0, 0, .3, 0), "overlapping centers");
        System.out.println("Prowler strike: OK");
    }
}
