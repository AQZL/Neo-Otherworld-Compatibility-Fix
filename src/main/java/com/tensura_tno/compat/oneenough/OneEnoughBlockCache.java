package com.tensura_tno.compat.oneenough;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class OneEnoughBlockCache<B, L> {
    public interface BlockRegistry<B, L> {
        String idOf(B block);

        B findBlock(String id);

        boolean hasTag(B block, L lookup, String tagId);
    }

    private final BlockRegistry<B, L> registry;
    private volatile Snapshot<B, L> current = new Snapshot<>(Map.of(), Map.of());

    public OneEnoughBlockCache(BlockRegistry<B, L> registry) {
        this.registry = registry;
    }

    public synchronized void replaceRules(Map<String, String> blocks, Map<String, String> tags) {
        current = new Snapshot<>(immutableCopy(blocks), immutableCopy(tags));
    }

    public synchronized void invalidateResults() {
        Snapshot<B, L> previous = current;

        current = new Snapshot<>(previous.blocks, previous.tags);
    }

    public Optional<B> resolve(B source, L lookup) {
        if (source == null) return Optional.empty();
        while (true) {
            Snapshot<B, L> snapshot = current;
            if (snapshot.blocks.isEmpty() && snapshot.tags.isEmpty()) return Optional.empty();

            ConcurrentHashMap<B, Optional<B>> results = snapshot.resultsFor(lookup);
            Optional<B> result = results.get(source);
            if (result == null) {
                String direct = snapshot.blocks.get(registry.idOf(source));

                B resolved = direct != null ? registry.findBlock(direct) : resolveTags(snapshot, source, lookup);
                result = Optional.ofNullable(resolved);
                Optional<B> existing = results.putIfAbsent(source, result);
                if (existing != null) result = existing;
            }
            if (snapshot == current) return result;
        }
    }

    public Optional<B> resolveDirect(B source) {
        if (source == null) return Optional.empty();
        Snapshot<B, L> snapshot = current;
        if (snapshot.blocks.isEmpty()) return Optional.empty();
        String target = snapshot.blocks.get(registry.idOf(source));
        return target == null ? Optional.empty() : Optional.ofNullable(registry.findBlock(target));
    }

    public Optional<B> resolveByTags(B source, L lookup) {
        return source == null ? Optional.empty() : Optional.ofNullable(resolveTags(current, source, lookup));
    }

    private B resolveTags(Snapshot<B, L> snapshot, B source, L lookup) {
        for (Map.Entry<String, String> rule : snapshot.tags.entrySet()) {
            if (registry.hasTag(source, lookup, rule.getKey())) {
                B target = registry.findBlock(rule.getValue());
                if (target != null) return target;
            }
        }
        return null;
    }

    private static Map<String, String> immutableCopy(Map<String, String> map) {
        return Collections.unmodifiableMap(new LinkedHashMap<>(map));
    }

    private static final class Snapshot<B, L> {
        private final Map<String, String> blocks;
        private final Map<String, String> tags;
        private final Map<L, LookupResults<B, L>> lookups = new IdentityHashMap<>();
        private volatile LookupResults<B, L> lastLookup;

        private Snapshot(Map<String, String> blocks, Map<String, String> tags) {
            this.blocks = blocks;
            this.tags = tags;
        }

        private ConcurrentHashMap<B, Optional<B>> resultsFor(L lookup) {
            LookupResults<B, L> last = lastLookup;
            if (last != null && last.lookup == lookup) return last.results;
            synchronized (lookups) {
                LookupResults<B, L> found = lookups.get(lookup);
                if (found == null) {
                    found = new LookupResults<>(lookup);
                    lookups.put(lookup, found);
                }
                lastLookup = found;
                return found.results;
            }
        }
    }

    private static final class LookupResults<B, L> {
        private final L lookup;
        private final ConcurrentHashMap<B, Optional<B>> results = new ConcurrentHashMap<>();

        private LookupResults(L lookup) {
            this.lookup = lookup;
        }
    }
}
