package illa4257.i4Framework.base.layouts;

import illa4257.i4Framework.base.components.Component;
import illa4257.i4Framework.base.points.PointSet;
import illa4257.i4Framework.base.points.ops.PPointAdd;

import java.util.ArrayList;

public class VerticalList implements Layout {
    private final ArrayList<Component> components = new ArrayList<>();

    public final PointSet startY = new PointSet(), gapY = new PointSet();

    @Override
    public synchronized void add(final Component component) {
        if (components.isEmpty()) {
            component.setStartY(startY);
            components.add(component);
            return;
        }
        component.setStartY(new PPointAdd(gapY, components.get(components.size() - 1).endY));
        components.add(component);
    }

    @Override
    public synchronized void remove(final Component component) {

    }
}