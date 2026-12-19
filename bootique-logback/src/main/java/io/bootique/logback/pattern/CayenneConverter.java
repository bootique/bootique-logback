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

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.pattern.CompositeConverter;

/**
 * A converter for the "%cayenne(..)" pattern word that adds ANSI colors to Cayenne 5.0 / 6.0 SQL logs. Events of
 * any other logger are passed through unchanged. Intended for console appenders only.
 *
 * @since 4.0
 */
public class CayenneConverter extends CompositeConverter<ILoggingEvent> {

    @Override
    protected String transform(ILoggingEvent event, String in) {

        if (in == null || !CayenneLogHighlighter.LOGGER_NAME.equals(event.getLoggerName())) {
            return in;
        }

        try {
            return CayenneLogHighlighter.highlight(in);
        } catch (RuntimeException e) {
            // never let coloring break logging
            return in;
        }
    }
}
