package com.example.foundit.ui;

import com.example.foundit.R;
import com.example.foundit.model.Item;

/** Items that people have found and want to return. */
public class FoundItemsFragment extends BaseItemsFragment {

    @Override
    protected String type() {
        return Item.TYPE_FOUND;
    }

    @Override
    protected int sectionTitle() {
        return R.string.section_found;
    }
}
