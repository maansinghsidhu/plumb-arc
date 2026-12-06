package io.appfactory.plumbarc.ui

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

sealed interface UiText {
    data class Dynamic(val value: String) : UiText

    data class Resource(@StringRes val resId: Int, val args: List<Any> = emptyList()) : UiText {
        constructor(@StringRes resId: Int, vararg args: Any) : this(resId, args.toList())
    }

    fun resolve(context: Context): String = when (this) {
        is Dynamic -> value
        is Resource -> resolveResource(context, resId, args)
    }

    @Composable
    fun asString(): String = when (this) {
        is Dynamic -> value
        is Resource -> resolveComposableResource(resId, args)
    }
}

internal fun resolveResource(context: Context, @StringRes resId: Int, args: List<Any>): String = when (args.size) {
    0 -> context.getString(resId)
    1 -> context.getString(resId, args[0])
    2 -> context.getString(resId, args[0], args[1])
    3 -> context.getString(resId, args[0], args[1], args[2])
    4 -> context.getString(resId, args[0], args[1], args[2], args[3])
    else -> context.getString(resId, args[0], args[1], args[2], args[3], args[4])
}

@Composable
internal fun resolveComposableResource(@StringRes resId: Int, args: List<Any>): String = when (args.size) {
    0 -> stringResource(resId)
    1 -> stringResource(resId, args[0])
    2 -> stringResource(resId, args[0], args[1])
    3 -> stringResource(resId, args[0], args[1], args[2])
    4 -> stringResource(resId, args[0], args[1], args[2], args[3])
    else -> stringResource(resId, args[0], args[1], args[2], args[3], args[4])
}
