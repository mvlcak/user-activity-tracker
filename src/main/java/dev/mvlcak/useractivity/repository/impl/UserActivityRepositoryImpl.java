package dev.mvlcak.useractivity.repository.impl;

import dev.mvlcak.useractivity.domain.Stats;
import dev.mvlcak.useractivity.domain.UserId;
import dev.mvlcak.useractivity.repository.UserActivityRepository;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicBoolean;

public class UserActivityRepositoryImpl implements UserActivityRepository {

    private record UserState(boolean loggedIn, long modifications) {
        static final UserState NEW = new UserState(false, 0);

        UserState withLoggedIn(boolean value) {
            return new UserState(value, modifications);
        }

        UserState withModification() {
            return new UserState(loggedIn, modifications + 1);
        }
    }

    private final ConcurrentMap<UserId, UserState> dbState = new ConcurrentHashMap<>();

    @Override
    public void login(UserId userId) {
        dbState.compute(userId, (id, s) -> {
            UserState cur = (s == null) ? UserState.NEW : s;
            return cur.loggedIn() ? cur : cur.withLoggedIn(true);
        });
    }

    @Override
    public void logout(UserId userId) {
        dbState.computeIfPresent(userId, (id, s) ->
                s.loggedIn() ? s.withLoggedIn(false) : s);
    }

    @Override
    public boolean dataModify(UserId userId) {
        AtomicBoolean applied = new AtomicBoolean(false);
        dbState.computeIfPresent(userId, (id, s) -> {
            if (!s.loggedIn()) {
                return s;
            }
            applied.set(true);
            return s.withModification();
        });
        return applied.get();
    }

    @Override
    public Stats stats() {
        long loggedIn = 0;
        Map<UserId, Long> modifications = new LinkedHashMap<>();
        for (var e : dbState.entrySet()) {
            UserState s = e.getValue();
            if (s.loggedIn()) loggedIn++;
            modifications.put(e.getKey(), s.modifications());
        }
        return new Stats(loggedIn, Map.copyOf(modifications));
    }
}
