package com.nexuspay.fxp.pricing.publish;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nexuspay.fxp.core.Mode;
import com.nexuspay.fxp.gatewayclient.NexusRateClient;
import com.nexuspay.fxp.pricing.service.FxRateSimulationService;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RatePublisherTest {

    /** A NexusPay stand-in that records what fxp sends and answers with a fixed status. */
    static final class FakeNexus implements AutoCloseable {
        record Got(String path, String body, String demoHeader) { }

        final List<Got> got = new CopyOnWriteArrayList<>();
        final HttpServer server;
        volatile int status = 200;

        FakeNexus() throws IOException {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/", ex -> {
                got.add(new Got(ex.getRequestURI().getPath(), new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8),
                        ex.getRequestHeaders().getFirst("X-Demo-Mode")));
                byte[] b = (status == 200 ? "{\"id\":\"r1\"}" : "{\"statusCode\":\"RJCT\",\"reasonCode\":\"TE001\"}").getBytes(StandardCharsets.UTF_8);
                ex.sendResponseHeaders(status, b.length);
                ex.getResponseBody().write(b);
                ex.close();
            });
            server.start();
        }

        String url() {
            return "http://127.0.0.1:" + server.getAddress().getPort();
        }

        @Override
        public void close() {
            server.stop(0);
        }
    }

    private static final RateBook BOOK = () -> List.of(
            new RateBook.Line("DE", "EUR", "SG", "SGD", "FXPEUR0001", "FXPSGD0001", new BigDecimal("1.3774")),
            new RateBook.Line("SG", "SGD", "IN", "INR", "FXPSGD0001", "FXPINR0001", new BigDecimal("71.66149200")));

    private FakeNexus nexus;

    @BeforeEach
    void start() throws IOException {
        nexus = new FakeNexus();
    }

    @AfterEach
    void stop() {
        nexus.close();
    }

    /** No market movement, so the published rate is the base rate with exactly 8 decimals. */
    private RatePublisher publisher(String url) {
        return new RatePublisher(BOOK, new NexusRateClient(url, Duration.ofSeconds(2)),
                new FxRateSimulationService(BigDecimal.ZERO, new Random(1)), Mode.DEMO);
    }

    @Test
    void mockModeStubsNexusPayAndSendsNothing() {
        List<RatePublisher.Result> r = publisher(nexus.url()).publish(Mode.MOCK);
        assertEquals(2, r.size());
        assertTrue(r.stream().allMatch(x -> x.status().equals("STUBBED")));
        assertEquals("1.37740000", r.getFirst().rate());
        assertTrue(r.getFirst().nexusAnswer().contains("\"rate\":\"1.37740000\""));
        assertTrue(nexus.got.isEmpty());
    }

    @Test
    void demoModePostsEachCorridorMarkedDemo() {
        List<RatePublisher.Result> r = publisher(nexus.url()).publish(Mode.DEMO);
        assertTrue(r.stream().allMatch(x -> x.status().equals("PUBLISHED")));
        assertEquals(2, nexus.got.size());
        FakeNexus.Got first = nexus.got.getFirst();
        assertEquals("/v1/rates", first.path());
        assertEquals("true", first.demoHeader());
        assertEquals("{\"sourceCountry\":\"DE\",\"sourceCurrency\":\"EUR\",\"destinationCountry\":\"SG\",\"destinationCurrency\":\"SGD\",\"rate\":\"1.37740000\"}",
                first.body());
    }

    @Test
    void liveModeIsNotMarked() {
        publisher(nexus.url()).publish(Mode.LIVE);
        assertNull(nexus.got.getFirst().demoHeader());
    }

    @Test
    void refusedRateIsReportedAndTheRestStillGo() {
        nexus.status = 400;
        List<RatePublisher.Result> r = publisher(nexus.url()).publish(Mode.DEMO);
        assertEquals(2, nexus.got.size());
        assertTrue(r.stream().allMatch(x -> x.status().equals("FAILED") && x.httpStatus() == 400 && x.nexusAnswer().contains("TE001")));
    }

    @Test
    void unreachableNexusPayIsAFailureNotACrash() {
        String url = nexus.url();
        nexus.close();
        List<RatePublisher.Result> r = publisher(url).publish(Mode.DEMO);
        assertTrue(r.stream().allMatch(x -> x.status().equals("FAILED") && x.httpStatus() == 0));
    }

    @Test
    void scheduleOnlyRunsWhenConnected() {
        publisher("").publishOnSchedule();
        assertTrue(nexus.got.isEmpty());
        publisher(nexus.url()).publishOnSchedule();
        assertEquals(2, nexus.got.size());
        assertEquals("true", nexus.got.getFirst().demoHeader());
    }

    @Test
    void scheduledModeCannotBeMock() {
        assertThrows(IllegalArgumentException.class, () -> new RatePublisher(BOOK, new NexusRateClient("", Duration.ofSeconds(1)),
                new FxRateSimulationService(BigDecimal.ZERO, new Random(1)), Mode.MOCK));
    }

    @Test
    void publishedRatesAlwaysHaveEightDecimals() {
        RatePublisher moving = new RatePublisher(BOOK, new NexusRateClient("", Duration.ofSeconds(1)),
                new FxRateSimulationService(new BigDecimal("0.0010"), new Random(7)), Mode.DEMO);
        for (int i = 0; i < 50; i++) {
            moving.publish(Mode.MOCK).forEach(x -> assertTrue(RatePublisher.eightDecimals(x.rate()), x.rate()));
        }
    }
}
