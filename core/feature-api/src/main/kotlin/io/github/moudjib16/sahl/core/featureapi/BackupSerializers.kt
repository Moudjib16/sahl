package io.github.moudjib16.sahl.core.featureapi

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

/** Moments as epoch milliseconds, the way the databases store them. */
object InstantAsMillis : KSerializer<Instant> {
    override val descriptor = PrimitiveSerialDescriptor("sahl.Instant", PrimitiveKind.LONG)
    override fun serialize(encoder: Encoder, value: Instant) = encoder.encodeLong(value.toEpochMilli())
    override fun deserialize(decoder: Decoder): Instant = Instant.ofEpochMilli(decoder.decodeLong())
}

/** Calendar days as ISO text ("2026-12-08"), readable in the backup file. */
object LocalDateAsText : KSerializer<LocalDate> {
    override val descriptor = PrimitiveSerialDescriptor("sahl.LocalDate", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: LocalDate) = encoder.encodeString(value.toString())
    override fun deserialize(decoder: Decoder): LocalDate = LocalDate.parse(decoder.decodeString())
}

/** Times of day as ISO text ("09:30"), readable in the backup file. */
object LocalTimeAsText : KSerializer<LocalTime> {
    override val descriptor = PrimitiveSerialDescriptor("sahl.LocalTime", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: LocalTime) = encoder.encodeString(value.toString())
    override fun deserialize(decoder: Decoder): LocalTime = LocalTime.parse(decoder.decodeString())
}

/** Months as ISO text ("2026-12"). */
object YearMonthAsText : KSerializer<YearMonth> {
    override val descriptor = PrimitiveSerialDescriptor("sahl.YearMonth", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: YearMonth) = encoder.encodeString(value.toString())
    override fun deserialize(decoder: Decoder): YearMonth = YearMonth.parse(decoder.decodeString())
}
