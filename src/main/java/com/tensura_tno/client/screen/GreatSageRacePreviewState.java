package com.tensura_tno.client.screen;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class GreatSageRacePreviewState<T> {
    private final Map<Object, T> racesByCard = new IdentityHashMap<>();

    public void bind(List<?> cards, List<? extends T> races) {
        clear();
        if (cards.size() != races.size()) return;
        for (int i = 0; i < cards.size(); i++) {
            racesByCard.put(cards.get(i), races.get(i));
        }
    }

    public T raceFor(Object card) {
        return racesByCard.get(card);
    }

    public void clear() {
        racesByCard.clear();
    }
}
