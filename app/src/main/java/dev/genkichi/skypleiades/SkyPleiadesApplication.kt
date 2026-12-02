package dev.genkichi.skypleiades

import android.app.Application

/**
 * アプリ全体を表すクラス。部品の置き場（[AppContainer]）を 1 つ持つ。
 *
 * Android は、アプリのプロセスを始めるときにこのクラスのオブジェクトを 1 つ作り、
 * プロセスが終わるまで使い続ける。そのため、ここに持たせた部品は、どの画面からも同じものを使用できる。
 */
class SkyPleiadesApplication : Application() {
    val appContainer: AppContainer by lazy {
        AppContainer(this)
    }
}
