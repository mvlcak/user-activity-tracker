package dev.mvlcak.useractivity.service;

import dev.mvlcak.useractivity.domain.Stats;
import dev.mvlcak.useractivity.domain.UserId;
import dev.mvlcak.useractivity.repository.UserActivityRepository;

import java.io.PrintStream;
import java.util.logging.Level;
import java.util.logging.Logger;

public class UserActivityService {

    private static final Logger log = Logger.getLogger(UserActivityService.class.getName());

    private final UserActivityRepository userActivityRepository;
    private final PrintStream out;

    public UserActivityService(UserActivityRepository userActivityRepository, PrintStream out) {
        this.userActivityRepository = userActivityRepository;
        this.out = out;
    }

    public void login(UserId userId) {
        userActivityRepository.login(userId);
    }

    public void logout(UserId userId) {
        userActivityRepository.logout(userId);
    }

    public void dataModify(UserId userId) {
        if (userActivityRepository.dataModify(userId)) {
            log.log(Level.INFO, "Data modified by logged in user: {0}", userId);
        }
    }

    public void stats() {
        Stats stats = userActivityRepository.stats();
        out.println("Logged-in users: " + stats.loggedUsers());
        out.println("Data modifications per user:");
        stats.dataModifications().forEach((user, count) -> out.println("  " + user.id() + ": " + count));
    }

}
