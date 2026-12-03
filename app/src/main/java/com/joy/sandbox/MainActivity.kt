package com.joy.sandbox

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.joy.sandbox.application.SandBoxApplication
import com.joy.sandbox.core.navigation.ScreenContentProvider
import com.joy.sandbox.core.navigation.router.JoyRouter
import com.joy.sandbox.core.ui.ViewModelFactory
import com.joy.sandbox.core.ui.snackbar.flow.SnackBarManagerFlow
import javax.inject.Inject

class MainActivity : ComponentActivity() {

    @Inject
    lateinit var router: JoyRouter

    @Inject
    lateinit var viewModelFactory: ViewModelFactory

    @Inject
    lateinit var screenContentProviders: Map<String, @JvmSuppressWildcards ScreenContentProvider>

    @Inject
    lateinit var snackBarManagerFlow: SnackBarManagerFlow

    override fun onCreate(savedInstanceState: Bundle?) {
        SandBoxApplication.INSTANCE.appComponent.inject(this)
        super.onCreate(savedInstanceState)

        setContent {
            SandBoxAppContent(
                router = router,
                viewModelFactory = viewModelFactory,
                contentProviders = screenContentProviders,
                snackBarManagerFlow = snackBarManagerFlow,
                // Холодный старт по тапу из уведомления: route цели
                // навигируется в AppContent после attach роутера.
                openRoute = intent?.getStringExtra(JoyRouter.EXTRA_OPEN_ROUTE),
            )
        }
    }

    /**
     * Тёплый старт (SINGLE_TOP): приложение уже открыто — роутер давно
     * подключён, навигируем сразу, без плагинга через Compose.
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(JoyRouter.EXTRA_OPEN_ROUTE)?.let(::navigateToRoute)
    }

    /** Маппинг route → экран — через Dagger-мапу провайдеров фич. */
    private fun navigateToRoute(route: String) {
        val screen = screenContentProviders[route]?.screen ?: return
        router.navigateTo(screen)
    }
}
