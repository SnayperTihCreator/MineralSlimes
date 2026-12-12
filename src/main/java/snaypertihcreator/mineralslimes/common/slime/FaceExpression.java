package snaypertihcreator.mineralslimes.common.slime;

public enum FaceExpression {
    WINCE("wince", new UvRect(1, 1, 13, 13)),
    FERAL("feral", new UvRect(15, 1, 13, 13)),
    ELATED("elated", new UvRect(29, 1, 13, 13)),
    ANGRY("angry", new UvRect(43, 1, 13, 13)),

    GRIMACE("grimace", new UvRect(1, 15, 13, 13)),
    ATTACKING("attacking", new UvRect(15, 15, 13, 13)),
    GLITCHED("glitched", new UvRect(29, 15, 13, 13)),
    CHOMPING("chomping", new UvRect(43, 15, 13, 13)),

    STARVING("starving", new UvRect(1, 29, 13, 13)),
    HUNGRY("hungry", new UvRect(15, 29, 13, 13)),
    SCARED("scared", new UvRect(29, 29, 13, 13)),
    AWE("awe", new UvRect(43, 29, 13, 13)),

    FRIED("fried", new UvRect(1, 43, 13, 13)),
    HAPPY("happy", new UvRect(15, 43, 13, 13)),

    SPECIAL1("special1", new UvRect(29, 43, 13, 13)),
    SPECIAL2("special2", new UvRect(43, 43, 13, 13)),
    ;


    public record UvRect(int u, int v, int width, int height) {}

    private final String tex_name;
    private final UvRect rect;

    FaceExpression(String name, UvRect rect) {
        this.tex_name = name;
        this.rect = rect;
    }

    public String getTextureName() {
        return this.tex_name;
    }

    public UvRect getUvRect() {
        return this.rect;
    }
}
