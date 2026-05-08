package tde.maps;

import javafx.scene.Node;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Rectangle;
import tde.model.Address;

import java.util.List;

public class BuildingMap extends AbstractMap<Address> {
    private final List<Address> addresses;
    private final Pane pane;

    public BuildingMap(String name, List<Address> addresses, Pane pane) {
        setName(name);
        this.addresses = addresses;
        this.pane = pane;
        setVisible(true);
    }

    @Override
    protected List<Address> getObjects() {
        return addresses;
    }

    @Override
    public Pane getPane() {
        return pane;
    }

    @Override
    public Rectangle getBoundingBox() {
        if (addresses == null || addresses.isEmpty()) {
            return new Rectangle(0, 0, 1, 1);
        }

        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;

        for (Address address : addresses) {
            double x = address.location().east();
            double y = address.location().north();

            minX = Math.min(minX, x);
            minY = Math.min(minY, y);
            maxX = Math.max(maxX, x);
            maxY = Math.max(maxY, y);
        }

        return new Rectangle(minX, minY, maxX - minX, maxY - minY);
    }

    @Override
    public Node getTool() {
        return null;
    }
}