package dev.frerot.moneylog.view.component;

import java.util.LinkedHashMap;
import java.util.Map;

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.remixicon.RemixiconAL;
import org.kordamp.ikonli.remixicon.RemixiconMZ;

public final class CategoryIcons {

    private static final Map<String, Ikon> ICONS = new LinkedHashMap<>();

    static {
        ICONS.put("food", RemixiconMZ.RESTAURANT_LINE);
        ICONS.put("transport", RemixiconAL.BUS_LINE);
        ICONS.put("home", RemixiconAL.HOME_4_LINE);
        ICONS.put("shopping", RemixiconMZ.SHOPPING_BAG_LINE);
        ICONS.put("bills", RemixiconAL.BILL_LINE);
        ICONS.put("health", RemixiconAL.HEART_PULSE_LINE);
        ICONS.put("entertainment", RemixiconMZ.MOVIE_LINE);
        ICONS.put("education", RemixiconAL.BOOK_OPEN_LINE);
        ICONS.put("travel", RemixiconMZ.PLANE_LINE);
        ICONS.put("salary", RemixiconAL.BRIEFCASE_LINE);
        ICONS.put("income", RemixiconMZ.MONEY_DOLLAR_CIRCLE_LINE);
        ICONS.put("gift", RemixiconAL.GIFT_LINE);
        ICONS.put("other", RemixiconMZ.PRICE_TAG_3_LINE);
    }

    private CategoryIcons() {
    }

    public static Ikon of(String key) {
        return key == null ? RemixiconMZ.PRICE_TAG_3_LINE : ICONS.getOrDefault(key, RemixiconMZ.PRICE_TAG_3_LINE);
    }

    public static Iterable<String> keys() {
        return ICONS.keySet();
    }
}
