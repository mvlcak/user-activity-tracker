package dev.mvlcak.useractivity.service;

import dev.mvlcak.useractivity.domain.Stats;
import dev.mvlcak.useractivity.domain.UserId;
import dev.mvlcak.useractivity.repository.UserActivityRepository;

import java.io.PrintStream;

public class UserActivityService {

    private final UserActivityRepository userActivityRepository;
    private final PrintStream out;

    public UserActivityService(UserActivityRepository userActivityRepository, PrintStream out) {
        this.userActivityRepository = userActivityRepository;
        this.out = out;
    }

    public void login(UserId userId) {
        if (userActivityRepository.login(userId)) {
            out.printf("User logged in: %s%n", userId.id());
        }
    }

    public void logout(UserId userId) {
        if (userActivityRepository.logout(userId)) {
            out.printf("User logged out: %s%n", userId.id());
        }
    }

    public void dataModify(UserId userId) {
        if (userActivityRepository.dataModify(userId)) {
            out.printf("Data modified by logged in user: %s%n", userId.id());
        }
    }

    public void stats() {
        Stats stats = userActivityRepository.stats();
        out.printf("Logged-in users: %s%n", stats.loggedInUsers());
        out.println("Data modifications per user:");
        stats.dataModifications().forEach((user, count) -> out.println("  " + user.id() + ": " + count));
    }

}
