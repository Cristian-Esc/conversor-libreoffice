
package mx.esserdi.conversor;

import org.gnome.adw.Application;
import org.gnome.gio.ApplicationFlags;

import mx.esserdi.conversor.controller.ConversorController;
import mx.esserdi.conversor.service.ConversorService;
import mx.esserdi.conversor.view.ConversorView;

public class ConversorApplication {

    public static void main(String[] args) {

        var app = new Application(
                "mx.esserdi.Conversor",
                ApplicationFlags.DEFAULT_FLAGS
        );

        var view = new ConversorView();
        var service = new ConversorService();

        var controller = new ConversorController(view, service);

        app.onActivate(() -> controller.start(app));

        System.exit(app.run(args));
    }
}
