package app.absentmotion

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivitySmokeTest {
    @Test
    fun mainActivityLaunchesAndRemainsAlive() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val activity = instrumentation.startActivitySync(
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        ) as MainActivity

        try {
            instrumentation.waitForIdleSync()
            assertFalse("MainActivity must not finish during startup", activity.isFinishing)
            assertFalse("MainActivity must not be destroyed after launch", activity.isDestroyed)
        } finally {
            activity.finish()
            instrumentation.waitForIdleSync()
        }
    }
}
