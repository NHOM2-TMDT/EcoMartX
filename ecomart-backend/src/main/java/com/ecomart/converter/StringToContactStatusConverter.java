package com.ecomart.converter;

import com.ecomart.entity.enums.ContactStatus;
import org.springframework.core.convert.converter.Converter;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;

@Component
public class StringToContactStatusConverter implements Converter<String, ContactStatus> {

    @Override
    public ContactStatus convert(@NonNull String source) {
        return ContactStatus.fromString(source);
    }
}
