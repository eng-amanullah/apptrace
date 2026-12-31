package com.apptrace.feature.db.tabledetail.model

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

/** Tree node representation for SharedPreferences / DataStore JSON viewer in Db Inspector. */
internal sealed class PrefTreeRow {
    abstract val stableKey: String
    abstract val depth: Int
    abstract val searchText: String

    data class ContainerStart(
        override val stableKey: String,
        val path: String,
        val keyName: String?,
        val isObject: Boolean,
        val count: Int,
        val isLast: Boolean,
        val isCollapsed: Boolean,
        override val depth: Int,
        val arrayIndex: Int? = null,
        val isObjectArray: Boolean = false,
    ) : PrefTreeRow() {
        override val searchText: String = keyName.orEmpty()
    }

    data class ContainerEnd(
        override val stableKey: String,
        val isObject: Boolean,
        val isLast: Boolean,
        override val depth: Int,
    ) : PrefTreeRow() {
        override val searchText: String = ""
    }

    data class Primitive(
        override val stableKey: String,
        val keyName: String?,
        val element: JsonPrimitive,
        val isLast: Boolean,
        override val depth: Int,
        val arrayIndex: Int? = null,
    ) : PrefTreeRow() {
        val formattedValue: String = if (element is JsonNull) {
            "null"
        } else if (element.isString) {
            "\"${element.content}\""
        } else {
            element.content
        }
        override val searchText: String = if (keyName != null) {
            "\"$keyName\": $formattedValue"
        } else {
            formattedValue
        }
    }
}
