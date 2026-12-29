package snaypertihcreator.mineralslimes.datagen.extra.wiki;

public enum SlimeContextKey {
    ID("id"),
    NAME("name"),
    DISPLAY_NAME("displayName"),
    DIET_FLAGS("dietFlags"),
    LIKE_FOODS("likeFoods"),
    PRODUCTS("products");

    private final String key;

    SlimeContextKey(String key) {
        this.key = key;
    }

    public String getKey() {
        return key;
    }
}
