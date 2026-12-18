package dev.mvlcak.useractivity.domain;

import java.util.Map;

public record Stats(Long loggedUsers, Map<UserId, Long> dataModifications) {
}
