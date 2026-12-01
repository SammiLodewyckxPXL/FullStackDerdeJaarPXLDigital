package be.maaltijdboxen.recipeservice.domain;

import java.text.Normalizer;
import java.util.Locale;

public final class IngredientNames {

    private IngredientNames() {
    }

    public static String normalize(String name) {
        String decomposed = Normalizer.normalize(name.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return decomposed.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}
