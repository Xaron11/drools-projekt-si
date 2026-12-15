package pl.put.si.wine.gui;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;

import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import pl.put.si.wine.engine.ExpertSystem;

public class WineApp extends Application {

    private final ExpertSystem expert = new ExpertSystem();

    private final BorderPane content = new BorderPane();
    private final Button back = new Button(Texts.ui("back"));
    private final Button restart = new Button(Texts.ui("restart"));
    private final Button next = new Button(Texts.ui("next"));

    private BooleanSupplier ready = () -> false;
    private Consumer<Object> submit = question -> {
    };

    @Override
    public void start(Stage stage) {
        Label title = new Label(Texts.ui("title"));
        title.getStyleClass().add("title");
        Label subtitle = new Label(Texts.ui("subtitle"));
        subtitle.getStyleClass().add("subtitle");
        VBox header = new VBox(4, title, subtitle);
        header.getStyleClass().add("header");

        back.setOnAction(e -> {
            expert.back();
            refresh();
        });
        restart.setOnAction(e -> {
            expert.restart();
            refresh();
        });
        next.setDefaultButton(true);
        next.setOnAction(e -> {
            submit.accept(expert.currentQuestion().orElseThrow());
            refresh();
        });
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox footer = new HBox(8, back, restart, spacer, next);
        footer.getStyleClass().add("footer");

        content.getStyleClass().add("content");
        BorderPane root = new BorderPane(content, header, null, footer, null);

        Scene scene = new Scene(root, 640, 560);
        scene.getStylesheets().add(getClass().getResource("/gui/style.css").toExternalForm());
        stage.setTitle(Texts.ui("title"));
        stage.setScene(scene);
        stage.setMinWidth(480);
        stage.setMinHeight(420);
        refresh();
        stage.show();
    }

    private void refresh() {
        back.setDisable(!expert.canGoBack());
        expert.currentQuestion().ifPresentOrElse(this::showQuestion, this::showResult);
    }

    private void showQuestion(Object question) {
        Label text = new Label(Texts.of(expert.questionId(question)));
        text.getStyleClass().add("question");
        text.setWrapText(true);
        Label hint = new Label(Texts.of(expert.selectionKind(question)));
        hint.getStyleClass().add("hint");

        VBox options = new VBox(10);
        options.getStyleClass().add("options");
        if (expert.isNumeric(question)) {
            options.getChildren().add(numberField(question));
        } else if (expert.isMultipleChoice(question)) {
            List<CheckBox> boxes = new ArrayList<>();
            for (Object option : expert.options(question)) {
                CheckBox box = new CheckBox(Texts.of(option));
                box.setUserData(option);
                box.selectedProperty().addListener((obs, was, is) -> updateNext());
                boxes.add(box);
            }
            options.getChildren().addAll(boxes);
            ready = () -> boxes.stream().anyMatch(CheckBox::isSelected);
            submit = q -> expert.answer(q, boxes.stream().filter(CheckBox::isSelected)
                    .map(CheckBox::getUserData).collect(Collectors.toList()));
        } else {
            ToggleGroup group = new ToggleGroup();
            for (Object option : expert.options(question)) {
                RadioButton radio = new RadioButton(Texts.of(option));
                radio.setUserData(option);
                radio.setToggleGroup(group);
                options.getChildren().add(radio);
            }
            group.selectedToggleProperty().addListener((obs, was, is) -> updateNext());
            ready = () -> group.getSelectedToggle() != null;
            submit = q -> expert.answer(q, List.of(group.getSelectedToggle().getUserData()));
        }

        show(new VBox(6, text, hint, options));
        next.setVisible(true);
        updateNext();
    }

    private Node numberField(Object question) {
        int min = expert.numberSetting(question, "min");
        int max = expert.numberSetting(question, "max");
        Spinner<Integer> spinner = new Spinner<>(min, max,
                expert.numberSetting(question, "initial"), expert.numberSetting(question, "step"));
        spinner.setEditable(true);
        spinner.setPrefWidth(120);
        ToIntFunction<String> parse = text -> Math.max(min, Math.min(max, Integer.parseInt(text.trim())));
        spinner.getEditor().textProperty().addListener((obs, was, is) -> updateNext());
        ready = () -> {
            try {
                parse.applyAsInt(spinner.getEditor().getText());
                return true;
            } catch (NumberFormatException e) {
                return false;
            }
        };
        submit = q -> expert.answer(q, parse.applyAsInt(spinner.getEditor().getText()));

        Label unit = new Label(Texts.unit(expert.questionId(question)));
        Label range = new Label(min + " - " + max);
        range.getStyleClass().add("hint");
        HBox field = new HBox(8, spinner, unit, range);
        field.setAlignment(Pos.CENTER_LEFT);
        return field;
    }

    private void updateNext() {
        next.setDisable(!ready.getAsBoolean());
    }

    private void showResult() {
        ready = () -> false;
        next.setVisible(false);

        VBox result = new VBox(12);
        Label heading = new Label(Texts.ui("result"));
        heading.getStyleClass().add("question");
        result.getChildren().add(heading);

        Map<Object, List<String>> reasons = new LinkedHashMap<>();
        for (Object recommendation : expert.recommendations()) {
            reasons.computeIfAbsent(expert.wine(recommendation), w -> new ArrayList<>())
                    .add(expert.reason(recommendation));
        }
        if (reasons.isEmpty()) {
            result.getChildren().add(new Label(Texts.ui("noResult")));
        }
        reasons.forEach((wine, why) -> result.getChildren().add(wineCard(wine, why)));
        expert.bottles().ifPresent(bottles -> result.getChildren().add(
                new Label(MessageFormat.format(Texts.ui("quantity"), bottles))));

        Label answersHeading = new Label(Texts.ui("answers"));
        answersHeading.getStyleClass().add("section");
        result.getChildren().add(answersHeading);
        for (Object answer : expert.answerHistory()) {
            Object questionId = expert.answeredQuestion(answer);
            String values = expert.numericValue(answer)
                    .map(value -> value + " " + Texts.unit(questionId))
                    .orElseGet(() -> expert.selected(answer).stream().map(Texts::of)
                            .collect(Collectors.joining(", ")));
            Label line = new Label(Texts.of(questionId) + "  →  " + values);
            line.setWrapText(true);
            result.getChildren().add(line);
        }
        show(result);
    }

    private Node wineCard(Object wine, List<String> why) {
        Label name = new Label(Texts.of(wine));
        name.getStyleClass().add("wine");
        Label description = new Label(Texts.description(wine));
        description.setWrapText(true);
        Label reason = new Label(Texts.ui("reason") + ": " + String.join("; ", why));
        reason.getStyleClass().add("hint");
        reason.setWrapText(true);
        VBox text = new VBox(4, name, description, reason);
        HBox.setHgrow(text, Priority.ALWAYS);
        HBox card = new HBox(14, text);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("card");
        Images.of(wine).ifPresent(image -> {
            ImageView picture = new ImageView(image);
            picture.setFitHeight(96);
            picture.setPreserveRatio(true);
            picture.setSmooth(true);
            card.getChildren().add(0, picture);
        });
        return card;
    }

    private void show(Node node) {
        ScrollPane scroll = new ScrollPane(node);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("scroll");
        BorderPane.setAlignment(node, Pos.TOP_LEFT);
        content.setCenter(scroll);
    }
}
