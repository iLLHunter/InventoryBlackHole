package inventoryblackhole;

public record BlackHoleLayout(int width, int height, int columns, int rows, int visibleRows,
                              int gridX, int gridY, int textY, int inventoryLabelY, int inventoryY) {
    public static final int MAX_VISIBLE_ROWS = 5;
    public static final int SCROLLBAR_WIDTH = 12;

    public static BlackHoleLayout of(BlackHoleTier tier) {
        int slots = tier.filterSlots();
        int columns = slots >= 27 ? 9 : (int) Math.round(Math.sqrt(slots));
        int rows = (slots + columns - 1) / columns;
        int visibleRows = Math.min(rows, MAX_VISIBLE_ROWS);
        boolean scrolls = rows > visibleRows;
        int width = scrolls ? 176 + SCROLLBAR_WIDTH + 2 : 176;
        int textY = 18;
        int gridY = textY + 20;
        int gridX = scrolls ? 7 : (width - columns * 18) / 2;
        int gridBottom = gridY + visibleRows * 18;
        int inventoryLabelY = gridBottom + 4;
        int inventoryY = inventoryLabelY + 11;
        int height = inventoryY + 58 + 18 + 6;
        return new BlackHoleLayout(width, height, columns, rows, visibleRows, gridX, gridY, textY, inventoryLabelY, inventoryY);
    }

    public boolean scrolls() {
        return rows > visibleRows;
    }

    public int scrollbarX() {
        return gridX + columns * 18 + 3;
    }
}
