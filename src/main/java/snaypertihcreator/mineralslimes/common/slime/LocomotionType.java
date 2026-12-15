package snaypertihcreator.mineralslimes.common.slime;

public enum LocomotionType {
    BOUNCE(0.42, 0.28, 4),
    HJUMP(0.85, 0.35, 6),
    POUNCE(0.45, 0.30, 4),
    ROLL(0.38, 0.25, 5),
    FLY(0.0, 0.25, 0),
    SLIDE(0.0, 0.25, 0),
    QUANTUM(0.42, 0.28, 4),
    BOOM(0.50, 0.30, 4),
    CRAWL(0.0, 0.18, 0),
    STALK(0.0, 0.15, 0)
    ;

    private final double jumpVelocity;
    private final double forwardImpulse;
    private final int hopCooldown;

    LocomotionType(double jumpVelocity, double forwardImpulse, int hopCooldown) {
        this.jumpVelocity = jumpVelocity;
        this.forwardImpulse = forwardImpulse;
        this.hopCooldown = hopCooldown;
    }

    public double jumpVelocity() { return jumpVelocity; }
    public double forwardImpulse() { return forwardImpulse; }
    public int hopCooldown() { return hopCooldown; }
    public boolean isAirborne() { return this == FLY; }
    public boolean isGlider() { return this == SLIDE; }
    public boolean isCrawler() { return this == CRAWL || this == STALK; }
    public boolean canJump() { return this.jumpVelocity > 0.0; }
}
