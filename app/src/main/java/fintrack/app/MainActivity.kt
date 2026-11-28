// FinTrack app shell (A6). M0 stub: onboarding starts at M1 (A6-002). No UI framework yet.
package fintrack.app

import android.app.Activity
import android.os.Bundle
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TextView(this).apply {
            text = getString(R.string.app_name) + " — scaffold (M0). Onboarding lands in M1."
            textSize = 18f
            setPadding(48, 96, 48, 48)
        })
    }
}
