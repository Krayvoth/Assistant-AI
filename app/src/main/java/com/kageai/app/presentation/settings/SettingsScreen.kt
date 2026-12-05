package com.kageai.app.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kageai.app.R
import com.kageai.app.domain.usecase.KeyStatus
import com.kageai.app.presentation.common.asText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text(stringResource(R.string.common_back)) }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_key_section),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            val keyStatus = state.keyStatus
            Text(
                text = when (keyStatus) {
                    is KeyStatus.Saved -> stringResource(R.string.settings_key_saved, keyStatus.masked)
                    KeyStatus.Missing -> stringResource(R.string.settings_key_missing)
                },
                style = MaterialTheme.typography.bodyMedium
            )
            OutlinedTextField(
                value = state.keyInput,
                onValueChange = viewModel::onKeyInputChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.settings_key_input_label)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
            )
            Button(
                onClick = viewModel::onSaveKey,
                enabled = !state.isBusy,
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.settings_btn_save)) }
            OutlinedButton(
                onClick = viewModel::onCheckStoredKey,
                enabled = !state.isBusy && keyStatus is KeyStatus.Saved,
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.settings_btn_check)) }
            OutlinedButton(
                onClick = viewModel::onDeleteKey,
                enabled = !state.isBusy && keyStatus is KeyStatus.Saved,
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.settings_btn_delete)) }

            if (state.isBusy) {
                CircularProgressIndicator()
            }
            val message = state.message
            if (message != null) {
                MessageText(message)
            }

            Text(
                text = stringResource(R.string.settings_get_key),
                style = MaterialTheme.typography.bodySmall
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.settings_model_section),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = state.model,
                onValueChange = viewModel::onModelInputChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.settings_model_label)) },
                singleLine = true
            )
            Text(
                text = stringResource(R.string.settings_model_hint),
                style = MaterialTheme.typography.bodySmall
            )
            OutlinedButton(
                onClick = viewModel::onSaveModel,
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.settings_btn_model_save)) }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.settings_privacy),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun MessageText(message: SettingsMessage) {
    val isError = message is SettingsMessage.Failure || message is SettingsMessage.ModelInvalid
    val text = when (message) {
        SettingsMessage.KeySaved -> stringResource(R.string.msg_key_saved)
        SettingsMessage.KeyValid -> stringResource(R.string.msg_key_valid)
        SettingsMessage.KeyDeleted -> stringResource(R.string.msg_key_deleted)
        SettingsMessage.ModelSaved -> stringResource(R.string.msg_model_saved)
        SettingsMessage.ModelInvalid -> stringResource(R.string.msg_model_invalid)
        is SettingsMessage.Failure -> message.error.asText()
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = if (isError) MaterialTheme.colorScheme.error else Color(0xFF2E7D32)
    )
}
