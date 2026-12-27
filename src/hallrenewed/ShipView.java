package hallrenewed;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.BaseCustomUIPanelPlugin;
import com.fs.starfarer.api.input.InputEventAPI;
import com.fs.starfarer.api.ui.PositionAPI;
import org.lwjgl.opengl.GL11;

import java.util.List;

/** A ship in 3D: drag turns it, the wheel zooms. Loaded when first drawn, redrawn only when the view changed. */
final class ShipView extends BaseCustomUIPanelPlugin {

    private static final float NEAR = 6f, FAR = 30f;

    private final String name;
    private final Runnable failed;
    private PositionAPI position;
    private ShipModel model;
    private boolean stopped, dragging, changed = true;
    private float yaw = 35f, pitch = 28f, distance = 14f;

    /** failed runs once if the model can't be shown. */
    ShipView(String name, Runnable failed) {
        this.name = name;
        this.failed = failed;
    }

    /** Frees the ship. The screen may still be drawn while it fades out: that must not load it again. */
    void stop() {
        stopped = true;
        ShipModel.freeCurrent();
    }

    @Override
    public void positionChanged(PositionAPI position) {
        this.position = position;
    }

    @Override
    public void processInput(List<InputEventAPI> events) {
        if (position == null) return;
        for (InputEventAPI event : events) {
            // A released button always ends the drag, whoever took the event.
            if (event.isMouseUpEvent()) dragging = false;
            if (event.isConsumed()) continue;
            if (event.isLMBDownEvent() && position.containsEvent(event)) {
                dragging = true;
                event.consume();
            } else if (event.isMouseMoveEvent() && dragging) {
                yaw += event.getDX() * 0.4f;
                pitch -= event.getDY() * 0.4f;
                changed = true;
                event.consume();
            } else if (event.isMouseScrollEvent() && position.containsEvent(event)) {
                distance = Math.max(NEAR, Math.min(FAR, distance * (event.getEventValue() > 0 ? 0.9f : 1.1f)));
                changed = true;
                event.consume();
            }
        }
    }

    @Override
    public void render(float alpha) {
        if (position == null || stopped) return;
        if (model == null || model.isGone()) {
            float scale = Global.getSettings().getScreenScaleMult() * 1.5f;
            model = ShipModel.open(name, Math.round(position.getWidth() * scale), Math.round(position.getHeight() * scale));
            changed = true;
            if (model == null) {
                stopped = true;
                failed.run();
                return;
            }
        }
        if (changed) model.draw(yaw, pitch, distance);
        changed = false;

        float x = position.getX(), y = position.getY(), w = position.getWidth(), h = position.getHeight();
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, model.picture());
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1f, 1f, 1f, alpha);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0f, 0f);
        GL11.glVertex2f(x, y);
        GL11.glTexCoord2f(1f, 0f);
        GL11.glVertex2f(x + w, y);
        GL11.glTexCoord2f(1f, 1f);
        GL11.glVertex2f(x + w, y + h);
        GL11.glTexCoord2f(0f, 1f);
        GL11.glVertex2f(x, y + h);
        GL11.glEnd();
        GL11.glPopAttrib();
    }
}
