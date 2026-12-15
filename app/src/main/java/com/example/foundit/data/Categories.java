package com.example.foundit.data;

import androidx.annotation.DrawableRes;

import com.example.foundit.R;

/**
 * The fixed list of item categories and the icon for each one.
 */
public final class Categories {

    public static final String BAGS = "Bags";
    public static final String ELECTRONICS = "Electronics";
    public static final String PHONES = "Phones";
    public static final String KEYS = "Keys";
    public static final String WALLETS = "Wallets";
    public static final String DOCUMENTS = "Documents";
    public static final String ACCESSORIES = "Accessories";
    public static final String OTHER = "Other";

    public static final String[] ALL = {
            BAGS, PHONES, ELECTRONICS, KEYS, WALLETS, DOCUMENTS, ACCESSORIES, OTHER
    };

    private Categories() {
    }

    /**
     * Macedonian words people may search with for a category. The category names on screen stay English;
     * these only feed the search text, so "чанта" or "kluc" also find reports by their category.
     */
    static String searchWords(String category) {
        if (category == null) return "";
        switch (category) {
            case BAGS: return "чанта чанти ранец ранци торба торби";
            case PHONES: return "телефон телефони мобилен";
            case ELECTRONICS: return "електроника слушалки полнач";
            case KEYS: return "клуч клучеви приврзок";
            case WALLETS: return "паричник паричници новчаник";
            case DOCUMENTS: return "документ документи лична карта индекс пасош";
            case ACCESSORIES: return "очила часовник накит шал додатоци";
            default: return "друго";
        }
    }

    @DrawableRes
    public static int icon(String category) {
        if (category == null) return R.drawable.ic_cat_other;
        switch (category) {
            case BAGS: return R.drawable.ic_cat_bags;
            case PHONES: return R.drawable.ic_cat_phones;
            case ELECTRONICS: return R.drawable.ic_cat_electronics;
            case KEYS: return R.drawable.ic_cat_keys;
            case WALLETS: return R.drawable.ic_cat_wallets;
            case DOCUMENTS: return R.drawable.ic_cat_documents;
            case ACCESSORIES: return R.drawable.ic_cat_accessories;
            default: return R.drawable.ic_cat_other;
        }
    }
}
