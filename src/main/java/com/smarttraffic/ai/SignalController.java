package com.smarttraffic.ai;

/** Decides how many seconds of green each road approach gets in one signal cycle. */
public interface SignalController {
    /**
     * @param demand vehicles waiting + arriving on each road
     * @return green seconds for each road (same order as demand)
     */
    int[] greenTimes(int[] demand, int cycleSec, int yellowSec);
}
