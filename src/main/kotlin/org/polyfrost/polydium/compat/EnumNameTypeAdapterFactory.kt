package org.polyfrost.polydium.compat

import com.google.gson.Gson
import com.google.gson.TypeAdapter
import com.google.gson.TypeAdapterFactory
import com.google.gson.reflect.TypeToken
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonWriter

object EnumNameTypeAdapterFactory : TypeAdapterFactory {
    @Suppress("UNCHECKED_CAST") // T is the enum type that was just checked
    override fun <T> create(gson: Gson, type: TypeToken<T>): TypeAdapter<T>? {
        val rawType = type.rawType
        if (!Enum::class.java.isAssignableFrom(rawType) || rawType == Enum::class.java) return null
        val enumType = if (rawType.isEnum) rawType else rawType.superclass
        val constants = enumType.enumConstants.associateBy { (it as Enum<*>).name }

        return object : TypeAdapter<Enum<*>?>() {
            override fun write(out: JsonWriter, value: Enum<*>?) {
                out.value(value?.name)
            }

            override fun read(reader: JsonReader) = constants[reader.nextString()] as Enum<*>?
        }.nullSafe() as TypeAdapter<T>
    }
}
