package ai.dronaaim.mobile

import android.app.Application
import android.util.Log
import com.amplifyframework.AmplifyException
import com.amplifyframework.auth.cognito.AWSCognitoAuthPlugin
import com.amplifyframework.core.Amplify
import com.amplifyframework.core.AmplifyConfiguration
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class DronaAimApp : Application() {

    override fun onCreate() {
        super.onCreate()
        configureAmplify()
    }

    /** Sets up Cognito sign-in. The pool and app client come from res/raw/amplifyconfiguration.json of the build flavour. */
    private fun configureAmplify() {
        try {
            Amplify.addPlugin(AWSCognitoAuthPlugin())
            Amplify.configure(AmplifyConfiguration.fromConfigFile(this, R.raw.amplifyconfiguration), this)
        } catch (e: AmplifyException) {
            Log.e(TAG, "Could not configure Amplify", e)
        }
    }

    private companion object {
        const val TAG = "DronaAimApp"
    }
}
