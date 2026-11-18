package Exile;

import Engine.FrameCapture;

import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

// Every scripted screenshot run, by name (-Dcapture.scenario=<name>).
// Each feature built by the agent loop adds its own scenario here.
public final class CaptureScenarios {
    private static final Map<String, Supplier<CaptureScenario>> SCENARIOS = new TreeMap<>();

    static {
        SCENARIOS.put("zone_start", ZoneStart::new);
    }

    private CaptureScenarios() {
    }

    public static CaptureScenario get(String name) {
        Supplier<CaptureScenario> scenario = SCENARIOS.get(name);
        if (scenario == null) {
            throw new IllegalArgumentException("Unknown capture scenario: " + name
                    + " (known: " + SCENARIOS.keySet() + ")");
        }
        return scenario.get();
    }

    // The first zone one second after it has loaded.
    private static class ZoneStart implements CaptureScenario {
        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (updatesInZone == 60) {
                FrameCapture.request("zone_start");
                FrameCapture.note("zone " + game.getCurrentZone().getInstance().getArea().getName()
                        + ", player at " + Math.round(game.getPlayer().getFeetX())
                        + "," + Math.round(game.getPlayer().getFeetY()));
            } else if (updatesInZone == 62) {
                game.stop();
            }
        }
    }
}
