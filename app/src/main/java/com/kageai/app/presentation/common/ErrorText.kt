package com.kageai.app.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.kageai.app.R
import com.kageai.app.ai.api.AiError

/** AI xatosini foydalanuvchiga tushunarli o'zbekcha matnga aylantiradi. */
@Composable
fun AiError.asText(): String = when (this) {
    AiError.NoApiKey -> stringResource(R.string.err_no_key)
    AiError.NoInternet -> stringResource(R.string.err_no_internet)
    AiError.Network -> stringResource(R.string.err_network)
    AiError.Timeout -> stringResource(R.string.err_timeout)
    AiError.InvalidKey -> stringResource(R.string.err_invalid_key)
    is AiError.PermissionDenied -> stringResource(R.string.err_permission)
    AiError.RateLimited -> stringResource(R.string.err_rate_limited)
    AiError.ModelNotFound -> stringResource(R.string.err_model_not_found)
    AiError.Blocked -> stringResource(R.string.err_blocked)
    AiError.EmptyResponse -> stringResource(R.string.err_empty)
    AiError.BadResponse -> stringResource(R.string.err_bad_response)
    is AiError.BadRequest -> stringResource(R.string.err_bad_request)
    is AiError.Server -> stringResource(R.string.err_server, code)
    is AiError.Unknown -> stringResource(R.string.err_unknown)
}
