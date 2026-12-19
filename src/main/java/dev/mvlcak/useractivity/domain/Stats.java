package dev.mvlcak.useractivity.domain;

import java.util.Map;

public record Stats(long loggedInUsers, Map<UserId, Long> dataModifications) {
}
