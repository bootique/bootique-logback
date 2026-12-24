/*
 * Licensed to ObjectStyle LLC under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ObjectStyle LLC licenses
 * this file to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */

package io.bootique.logback.pattern;

import ch.qos.logback.classic.pattern.MessageConverter;
import ch.qos.logback.classic.spi.ILoggingEvent;
import io.bootique.log.ANSIConverter;

import java.util.Set;

/**
 * Replaces the standard converter of the "%m" pattern word, passing the message through all registered
 * {@link ANSIConverter} objects one by one. Each converter decides whether to handle the message based on the logger
 * name.
 *
 * @since 4.0
 */
public class ANSIMessageConverter extends MessageConverter {

    private final Set<ANSIConverter> converters;

    public ANSIMessageConverter(Set<ANSIConverter> converters) {
        this.converters = converters;
    }

    @Override
    public String convert(ILoggingEvent event) {

        String message = super.convert(event);

        // Logback would count the escape codes when padding or truncating the message (e.g. "%.20m"), possibly
        // cutting off the "reset" code. So leaving such messages alone.
        if (message == null || getFormattingInfo() != null) {
            return message;
        }

        for (ANSIConverter converter : converters) {
            message = convert(converter, event.getLoggerName(), message);
        }

        return message;
    }

    private static String convert(ANSIConverter converter, String loggerName, String message) {
        try {
            String converted = converter.convert(loggerName, message);
            return converted != null ? converted : message;
        } catch (RuntimeException e) {
            // never let coloring break logging
            return message;
        }
    }
}
