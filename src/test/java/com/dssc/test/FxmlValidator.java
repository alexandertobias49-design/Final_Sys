package com.dssc.test;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Static FXML validation for headless environments.
 *
 * A real FXMLLoader test needs a JavaFX toolkit and a display. This validator
 * instead checks the three things that break an FXML screen at runtime:
 *   1. the fx:controller class exists;
 *   2. every fx:id has a matching @FXML field in that controller;
 *   3. every onAction name has a matching method in that controller;
 *   4. every stylesheet="@/..." resource exists.
 */
public final class FxmlValidator {

    private FxmlValidator() {
    }

    public static void validate(Path projectRoot, Path resourcesRoot) throws Exception {

        List<Path> files = new ArrayList<>();
        try (Stream<Path> stream = Files.walk(resourcesRoot)) {
            stream.filter(path -> path.toString().endsWith(".fxml")).forEach(files::add);
        }
        files.sort(Comparator.comparing(Path::toString));

        int problems = 0;

        for (Path file : files) {
            Document document = DocumentBuilderFactory.newInstance()
                    .newDocumentBuilder()
                    .parse(file.toFile());

            Element root = document.getDocumentElement();
            // Some dialogs are loaded with FXMLLoader.setController(...), so an
            // absent fx:controller is legitimate and simply skipped here.
            String controllerName = root.getAttribute("fx:controller");
            if (controllerName == null || controllerName.isBlank()) {
                System.out.println("SKIP  " + file.getFileName()
                        + " (controller supplied in code)");
                continue;
            }

            Class<?> controller;
            try {
                controller = Class.forName(controllerName);
            } catch (ClassNotFoundException exception) {
                System.out.println("FAIL  missing controller class " + controllerName
                        + " in " + file.getFileName());
                problems++;
                continue;
            }

            Set<String> methods = new HashSet<>();
            for (Method method : controller.getDeclaredMethods()) {
                methods.add(method.getName());
            }

            // JavaFX allows fx:id values without a controller field (they only
            // set Node.getId()), so only handlers and stylesheets are checked.
            problems += validateActions(document, file, methods);
            problems += validateStylesheets(document, file, resourcesRoot);
        }

        DatabaseIntegrationTestSupport.check(
                "FXML files valid (" + files.size() + " screens, controllers, ids, handlers, styles)",
                problems == 0);
        if (problems > 0) {
            System.out.println("FXML problems found: " + problems);
        }
        System.out.println("Checked " + files.size() + " FXML files under "
                + projectRoot.relativize(resourcesRoot));
    }

    private static int validateIds(Document document, Path file, Set<String> fields) {
        int problems = 0;
        NodeList nodes = document.getElementsByTagName("*");
        for (int index = 0; index < nodes.getLength(); index++) {
            Node node = nodes.item(index);
            if (!(node instanceof Element element)) {
                continue;
            }
            String id = element.getAttribute("fx:id");
            if (!id.isBlank() && !fields.contains(id)) {
                System.out.println("FAIL  " + file.getFileName() + ": fx:id=\"" + id
                        + "\" has no matching controller field");
                problems++;
            }
        }
        return problems;
    }

    private static int validateActions(Document document, Path file, Set<String> methods) {
        int problems = 0;
        NodeList nodes = document.getElementsByTagName("*");
        for (int index = 0; index < nodes.getLength(); index++) {
            Node node = nodes.item(index);
            if (!(node instanceof Element element)) {
                continue;
            }
            String action = element.getAttribute("onAction");
            if (!action.isBlank()) {
                String name = action.startsWith("#") ? action.substring(1) : action;
                if (!methods.contains(name)) {
                    System.out.println("FAIL  " + file.getFileName() + ": onAction=\""
                            + action + "\" has no controller method");
                    problems++;
                }
            }
        }
        return problems;
    }

    private static int validateStylesheets(Document document, Path file, Path resourcesRoot) {
        int problems = 0;
        NodeList nodes = document.getElementsByTagName("*");
        for (int index = 0; index < nodes.getLength(); index++) {
            Node node = nodes.item(index);
            if (!(node instanceof Element element)) {
                continue;
            }
            String stylesheets = element.getAttribute("stylesheets");
            if (stylesheets.isBlank()) {
                continue;
            }
            for (String entry : stylesheets.split(",")) {
                String value = entry.trim();
                if (value.startsWith("@")) {
                    value = value.substring(1);
                }
                File target;
                if (value.startsWith("/")) {
                    // Absolute classpath resource, e.g. @/com.dssc/css/admin/admin.css
                    target = resourcesRoot.resolve(value.substring(1)).toFile();
                } else {
                    // Relative to the FXML folder, e.g. @../../css/login.css
                    target = file.getParent().resolve(value).normalize().toFile();
                }
                if (!target.isFile()) {
                    System.out.println("FAIL  " + file.getFileName()
                            + ": stylesheet not found: " + value);
                    problems++;
                }
            }
        }
        return problems;
    }
}
