package com.v2ray.ang.util

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

open class MyContextWrapper(base: Context?) : ContextWrapper(base) {
    companion object {
        /**
         * Returns a context whose resources are resolved with [newLocale].
         *
         * Note: `Configuration.setLocale()` (API 24), `Configuration.setLocales()` (API 24)
         * and `Context.createConfigurationContext()` (API 17) do not exist on older
         * platforms. Because minSdkVersion is 16 there is no synthetic API outline in
         * between, so calling them below API 24 aborts the app with
         * `java.lang.NoSuchMethodError`. Each branch is therefore guarded by an explicit
         * SDK_INT check and the pre-N path uses the legacy `updateConfiguration()` API.
         */
        fun wrap(context: Context, newLocale: Locale?): Context {
            if (newLocale == null) {
                return context
            }

            val configuration = Configuration(context.resources.configuration)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                configuration.setLocale(newLocale)
                val localeList = LocaleList(newLocale)
                LocaleList.setDefault(localeList)
                configuration.setLocales(localeList)
                return context.createConfigurationContext(configuration)
            }

            // API 16-23: Configuration.setLocale() is API 24 as well, so assign the public
            // (deprecated) `locale` field instead and push the configuration to the resources.
            @Suppress("DEPRECATION")
            configuration.locale = newLocale
            @Suppress("DEPRECATION")
            context.resources.updateConfiguration(
                configuration,
                context.resources.displayMetrics
            )
            return ContextWrapper(context)
        }
    }
}
