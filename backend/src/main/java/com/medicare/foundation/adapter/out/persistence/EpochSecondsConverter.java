package com.medicare.foundation.adapter.out.persistence;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.time.Instant;

@Converter(autoApply=true)
public class EpochSecondsConverter implements AttributeConverter<Instant,Long> {
    @Override public Long convertToDatabaseColumn(Instant value) { return value==null?null:value.getEpochSecond(); }
    @Override public Instant convertToEntityAttribute(Long value) { return value==null?null:Instant.ofEpochSecond(value); }
}
