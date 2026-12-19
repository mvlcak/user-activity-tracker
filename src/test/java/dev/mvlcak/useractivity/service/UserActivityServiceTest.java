package dev.mvlcak.useractivity.service;

import dev.mvlcak.useractivity.domain.Stats;
import dev.mvlcak.useractivity.domain.UserId;
import dev.mvlcak.useractivity.repository.UserActivityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class UserActivityServiceTest {

    private static final UserId ALICE = new UserId("alice");
    private static final UserId BOB = new UserId("bob");
    private static final String NL = System.lineSeparator();

    private UserActivityRepository repository;
    private ByteArrayOutputStream output;
    private UserActivityService service;

    @BeforeEach
    void setUp() {
        repository = mock(UserActivityRepository.class);
        output = new ByteArrayOutputStream();
        service = new UserActivityService(repository, new PrintStream(output, true, StandardCharsets.UTF_8));
    }

    @Test
    void successfulLoginIsPrinted() {
        when(repository.login(ALICE)).thenReturn(true);

        service.login(ALICE);

        assertEquals("User logged in: alice" + NL, printed());
    }

    @Test
    void ignoredLoginPrintsNothing() {
        when(repository.login(ALICE)).thenReturn(false);

        service.login(ALICE);

        verify(repository).login(ALICE);
        assertEquals("", printed());
    }

    @Test
    void successfulLogoutIsPrinted() {
        when(repository.logout(ALICE)).thenReturn(true);

        service.logout(ALICE);

        assertEquals("User logged out: alice" + NL, printed());
    }

    @Test
    void ignoredLogoutPrintsNothing() {
        when(repository.logout(ALICE)).thenReturn(false);

        service.logout(ALICE);

        verify(repository).logout(ALICE);
        assertEquals("", printed());
    }

    @Test
    void recordedDataModificationIsPrinted() {
        when(repository.dataModify(ALICE)).thenReturn(true);

        service.dataModify(ALICE);

        assertEquals("Data modified by logged in user: alice" + NL, printed());
    }

    @Test
    void ignoredDataModificationPrintsNothing() {
        when(repository.dataModify(ALICE)).thenReturn(false);

        service.dataModify(ALICE);

        verify(repository).dataModify(ALICE);
        assertEquals("", printed());
    }

    @Test
    void statsPrintsLoggedInCountAndModificationsPerUser() {
        Map<UserId, Long> modifications = new LinkedHashMap<>();
        modifications.put(ALICE, 2L);
        modifications.put(BOB, 0L);
        when(repository.stats()).thenReturn(new Stats(1, modifications));

        service.stats();

        assertEquals("Logged-in users: 1" + NL
                + "Data modifications per user:" + NL
                + "  alice: 2" + NL
                + "  bob: 0" + NL, printed());
    }

    @Test
    void statsWithNoUsersPrintsOnlyHeader() {
        when(repository.stats()).thenReturn(new Stats(0, Map.of()));

        service.stats();

        assertEquals("Logged-in users: 0" + NL + "Data modifications per user:" + NL, printed());
    }

    private String printed() {
        return output.toString(StandardCharsets.UTF_8);
    }
}
