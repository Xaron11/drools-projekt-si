package pl.put.si.wine.gui;

import java.net.URL;
import java.util.Optional;

import javafx.scene.image.Image;

final class Images {

    private Images() {
    }

    static Optional<Image> of(Object symbol) {
        Enum<?> value = (Enum<?>) symbol;
        URL url = Images.class.getResource(
                "/images/" + value.getDeclaringClass().getSimpleName() + "/" + value.name() + ".png");
        return Optional.ofNullable(url).map(found -> new Image(found.toExternalForm()));
    }
}
