package com.krypticslade.humzacareer.autofill

import android.app.assist.AssistStructure
import android.content.Context
import android.os.CancellationSignal
import android.service.autofill.AutofillService
import android.service.autofill.Dataset
import android.service.autofill.FillCallback
import android.service.autofill.FillRequest
import android.service.autofill.FillResponse
import android.service.autofill.SaveCallback
import android.service.autofill.SaveRequest
import android.view.View
import android.view.autofill.AutofillId
import android.view.autofill.AutofillValue
import android.widget.RemoteViews
import com.krypticslade.humzacareer.data.WorkspaceManager
import java.util.Locale

/**
 * Optional device-level assist for standard Android Autofill fields.
 *
 * It never reads passwords, cookies, page contents or browser sessions. The
 * operating system only invokes this service after the user enables HCO as
 * the device's Autofill provider. The user chooses the offered dataset and
 * still submits the job application on the employer's own page.
 */
class HcoAutofillService : AutofillService() {

    override fun onFillRequest(
        request: FillRequest,
        cancellationSignal: CancellationSignal,
        callback: FillCallback
    ) {
        if (cancellationSignal.isCanceled) {
            callback.onSuccess(null)
            return
        }

        runCatching {
            val workspaceManager = WorkspaceManager(applicationContext)
            val workspaceId = workspaceManager.activeId()
            val prefs = getSharedPreferences(
                workspaceManager.preferencesName(workspaceId),
                Context.MODE_PRIVATE
            )

            // PIN-protected workspaces only expose profile fields for ten minutes
            // after a successful in-app unlock.
            if (workspaceManager.requiresPin(workspaceId) &&
                prefs.getLong(KEY_UNLOCKED_UNTIL, 0L) <= System.currentTimeMillis()
            ) {
                callback.onSuccess(null)
                return
            }

            val values = mapOf(
                "name" to prefs.getString("profile_name", "").orEmpty(),
                "email" to prefs.getString("profile_email", "").orEmpty(),
                "phone" to prefs.getString("profile_phone", "").orEmpty()
            ).filterValues { it.isNotBlank() }

            if (values.isEmpty()) {
                callback.onSuccess(null)
                return
            }

            val fieldIds = linkedMapOf<String, AutofillId>()
            request.fillContexts.lastOrNull()?.structure?.let { structure ->
                for (windowIndex in 0 until structure.windowNodeCount) {
                    collectFieldIds(structure.getWindowNodeAt(windowIndex).rootViewNode, fieldIds)
                }
            }

            if (fieldIds.isEmpty()) {
                callback.onSuccess(null)
                return
            }

            val presentation = RemoteViews(packageName, android.R.layout.simple_list_item_1).apply {
                setTextViewText(android.R.id.text1, "HCO · Fill saved profile")
            }
            val datasetBuilder = Dataset.Builder(presentation)
            var filledCount = 0
            fieldIds.forEach { (field, id) ->
                val value = values[field].orEmpty()
                if (value.isNotBlank()) {
                    datasetBuilder.setValue(id, AutofillValue.forText(value))
                    filledCount++
                }
            }

            if (filledCount == 0) {
                callback.onSuccess(null)
            } else {
                callback.onSuccess(FillResponse.Builder().addDataset(datasetBuilder.build()).build())
            }
        }.onFailure {
            callback.onFailure("HCO could not prepare profile suggestions.")
        }
    }

    override fun onSaveRequest(request: SaveRequest, callback: SaveCallback) {
        // HCO does not silently ingest form data from external websites.
        callback.onSuccess()
    }

    private fun collectFieldIds(
        node: AssistStructure.ViewNode,
        output: MutableMap<String, AutofillId>
    ) {
        val hints = node.autofillHints.orEmpty().map { it.lowercase(Locale.ROOT) }.toSet()
        val key = when {
            hints.any { it == View.AUTOFILL_HINT_NAME || it in setOf("name", "full-name") } -> "name"
            hints.any { it == View.AUTOFILL_HINT_EMAIL_ADDRESS || it in setOf("email", "emailaddress") } -> "email"
            hints.any { it == View.AUTOFILL_HINT_PHONE || it in setOf("tel", "telephone", "phone") } -> "phone"
            else -> null
        }
        val id = node.autofillId
        if (key != null && id != null && key !in output) output[key] = id

        for (index in 0 until node.childCount) {
            node.getChildAt(index)?.let { collectFieldIds(it, output) }
        }
    }

    private companion object {
        const val KEY_UNLOCKED_UNTIL = "hco_autofill_unlocked_until"
    }
}
