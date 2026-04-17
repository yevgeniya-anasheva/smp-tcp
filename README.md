JavaFX runtime is required to run this application's GUI.
It's not part of the JDK so needs to be downloaded here:
https://gluonhq.com/products/javafx/

To run the application VM options need to be specified like so:
--module-path "$PATH" --add-modules javafx.controls,javafx.fxml

where $PATH is the location of JavaFX SDK

Detailed instructions can be found here:
https://openjfx.io/openjfx-docs/#install-javafx