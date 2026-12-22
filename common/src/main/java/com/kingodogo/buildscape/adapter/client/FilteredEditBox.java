package com.kingodogo.buildscape.adapter.client;

import java.util.function.Predicate;

/** Client-only duck interface storing EditBox filter state on the widget instance. */
public interface FilteredEditBox {
    void buildscape$setFilter(Predicate<String> filter);
}
