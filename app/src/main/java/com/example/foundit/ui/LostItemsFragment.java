package com.example.foundit.ui;

import com.example.foundit.R;
import com.example.foundit.model.Item;

/** Items that people have lost and are looking for. */
public class LostItemsFragment extends BaseItemsFragment {

    @Override
    protected String type() {
        return Item.TYPE_LOST;
    }

    @Override
    protected int sectionTitle() {
        return R.string.section_lost;
    }
}
