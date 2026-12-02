package com.smarttraffic.ai;

/** Traditional fixed timing: every road gets an equal share, whatever the traffic. */
public class FixedController implements SignalController {
    @Override
    public int[] greenTimes(int[] demand, int cycleSec, int yellowSec) {
        int available = cycleSec - yellowSec * demand.length;
        int[] greens = new int[demand.length];
        for (int i = 0; i < greens.length; i++) greens[i] = available / demand.length;
        return greens;
    }
}
