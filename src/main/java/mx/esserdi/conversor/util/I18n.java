package mx.esserdi.conversor.util;

import java.util.List;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

/**
 * Textos en varios idiomas (mensajes.properties = español, base; _en, _pt, _fr).
 * El idioma es el del sistema; si no hay traducción para él, se usa español.
 */
public final class I18n {
    private static final List<String> IDIOMAS = List.of("es", "en", "pt", "fr");
    private static final String BASE = "mx.esserdi.conversor.mensajes";
    private static final ResourceBundle bundle = cargar(leerIdioma());

    private I18n() { }

    /** Texto traducido. Los marcadores {0}, {1}… se sustituyen por los argumentos. */
    public static String t(String clave, Object... args) {
        String texto;
        try {
            texto = bundle.getString(clave);
        } catch (MissingResourceException e) {
            return clave;
        }
        for (int i = 0; i < args.length; i++) {
			texto = texto.replace("{" + i + "}", String.valueOf(args[i]));
		}
        return texto;
    }

    private static String leerIdioma() {
        String sistema = Locale.getDefault().getLanguage();
        return IDIOMAS.contains(sistema) ? sistema : "es";
    }

    private static ResourceBundle cargar(String codigo) {
        return ResourceBundle.getBundle(BASE, Locale.forLanguageTag(codigo),
                ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES));
    }
}
