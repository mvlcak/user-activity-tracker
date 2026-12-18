package dev.mvlcak.useractivity.repository;

import dev.mvlcak.useractivity.domain.Stats;
import dev.mvlcak.useractivity.domain.UserId;

public interface UserActivityRepository {

    void login(UserId userId);

    void logout(UserId userId);

    boolean dataModify(UserId userId);

    Stats stats();
}
