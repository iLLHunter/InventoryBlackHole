package inventoryblackhole;

public enum BlackHoleTier {
    STONE("stone", 1, 4, 20, 0x8A8A8A),
    IRON("iron", 4, 16, 20, 0xE6E6E6),
    DIAMOND("diamond", 9, 32, 20, 0x4AEDD9),
    NETHERITE("netherite", 27, 64, 20, 0x8E5BA8),
    CREATIVE("creative", 81, Integer.MAX_VALUE, 1, 0xFF3FD4);

    private final String name;
    private final int filterSlots;
    private final int itemsPerOperation;
    private final int ticksPerOperation;
    private final int rimColor;

    BlackHoleTier(String name, int filterSlots, int itemsPerOperation, int ticksPerOperation, int rimColor) {
        this.name = name;
        this.filterSlots = filterSlots;
        this.itemsPerOperation = itemsPerOperation;
        this.ticksPerOperation = ticksPerOperation;
        this.rimColor = rimColor;
    }

    public String getSerializedName() {
        return name;
    }

    public String itemId() {
        return name + "_black_hole";
    }

    public int filterSlots() {
        return filterSlots;
    }

    public int itemsPerOperation() {
        return itemsPerOperation;
    }

    public int ticksPerOperation() {
        return ticksPerOperation;
    }

    public boolean unlimited() {
        return itemsPerOperation == Integer.MAX_VALUE;
    }

    public int rimColor() {
        return rimColor;
    }
}
