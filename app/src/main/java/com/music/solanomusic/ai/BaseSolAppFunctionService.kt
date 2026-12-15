package com.music.solanomusic.ai

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionDeclaration
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint
import com.music.solanomusic.ui.dj.SolDj
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Android 16 AppFunction endpoint so Gemini can hand a spoken request to Sol. */
@RequiresApi(Build.VERSION_CODES.BAKLAVA)
@AppFunctionServiceEntryPoint(
    serviceName = "SolAppFunctionService",
    appFunctionXmlFileName = "sol_app_function_service",
)
abstract class BaseSolAppFunctionService : AppFunctionService() {
    /**
     * Tells Sol what music to play or how to adjust the current selection.
     * Examples: "pon rap español", "más tranquilo", "esa no", "me gustó".
     * The response is spoken by Sol and returned to the assistant.
     *
     * @param request Natural-language music request or feedback from the user.
     * @return A short confirmation from Sol.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun tellSol(request: String): String = withContext(Dispatchers.Main.immediate) {
        SolDj.get(applicationContext).assistantCommand(request)
    }
}
