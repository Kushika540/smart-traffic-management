package com.smarttraffic.ai;

/**
 * AI adaptive timing: green time proportional to each road's demand (from the AI vehicle counts),
 * clamped between a minimum (pedestrian safety) and a maximum (so no road starves).
 *
 *   green[i] = available * demand[i] / totalDemand,   then clamp to [minGreen, maxGreen]
 */
public class AdaptiveAIController implements SignalController {
    private final int minGreen, maxGreen;

    public AdaptiveAIController(int minGreen, int maxGreen) {
        this.minGreen = minGreen;
        this.maxGreen = maxGreen;
    }

    @Override
    public int[] greenTimes(int[] demand, int cycleSec, int yellowSec) {
        int available = cycleSec - yellowSec * demand.length;
        int total = 0;
        for (int d : demand) total += d;
        if (total == 0) return new FixedController().greenTimes(demand, cycleSec, yellowSec);

        int[] greens = new int[demand.length];
        for (int i = 0; i < demand.length; i++) {
            int g = (int) Math.round((double) available * demand[i] / total);
            greens[i] = Math.max(minGreen, Math.min(maxGreen, g));
        }
        return greens;
    }
}
