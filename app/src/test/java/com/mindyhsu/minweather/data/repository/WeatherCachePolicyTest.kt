package com.mindyhsu.minweather.data.repository

import com.mindyhsu.minweather.fake.FakeClock

/**
 * TODO(TDD): write the rules test first, then make them pass in WeatherCachePolicy.
 *  - Current conditions are stale after about 10 minutes, the forecast after about an hour
 *  - A forecast whose slots are all over is not worth showing
 *  - Decide what happens when the device's clock is set back to before fetchedAt
 */
class WeatherCachePolicyTest {

    private val clock = FakeClock()
    private val policy = WeatherCachePolicy(clock)
}
