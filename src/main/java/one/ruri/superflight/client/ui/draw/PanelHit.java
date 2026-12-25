package one.ruri.superflight.client.ui.draw;

public record PanelHit(float x, float y, float width, float height, Runnable action) {
    public boolean contains(float logicalX, float logicalY) {
        return logicalX >= this.x
                && logicalX < this.x + this.width
                && logicalY >= this.y
                && logicalY < this.y + this.height;
    }
}
