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

package io.bootique.logback.appender;

import com.fasterxml.jackson.annotation.JsonTypeName;

import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.PatternLayout;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.Appender;
import ch.qos.logback.core.ConsoleAppender;
import ch.qos.logback.core.Layout;
import ch.qos.logback.core.encoder.LayoutWrappingEncoder;
import io.bootique.annotation.BQConfig;
import io.bootique.annotation.BQConfigProperty;
import io.bootique.log.ANSIConverter;
import io.bootique.logback.pattern.ANSIMessageConverter;
import jakarta.inject.Inject;
import jakarta.inject.Provider;

import java.util.List;
import java.util.Objects;
import java.util.Set;


@JsonTypeName("console")
@BQConfig("Appender that prints its output to stdout or stderr.")
public class ConsoleAppenderFactory extends AppenderFactory {

    private static final List<String> MESSAGE_WORDS = List.of("m", "msg", "message");

    private final Provider<Set<ANSIConverter>> ansiConverters;

    private ConsoleTarget target;
    private boolean ansi;

    @Inject
    public ConsoleAppenderFactory(Provider<Set<ANSIConverter>> ansiConverters) {
        this.ansiConverters = ansiConverters;
        this.target = ConsoleTarget.stdout;
    }

    /**
     * @deprecated factory getters should not be publicly accessible
     */
    @Deprecated(since = "4.0", forRemoval = true)
    public ConsoleTarget getTarget() {
        return target;
    }

    @BQConfigProperty("Whether the log should be sent to stdout or stderr. The default is 'stdout'")
    public void setTarget(ConsoleTarget target) {
        this.target = Objects.requireNonNull(target);
    }

    /**
     * @since 4.0
     */
    @BQConfigProperty("If true, log messages are colored with ANSI escape codes, using the converters provided by the " +
            "app modules. Applies to the message part of the pattern layout ('%m'). Other layouts " +
            "ignore it. The default is 'false'.")
    public void setAnsi(boolean ansi) {
        this.ansi = ansi;
    }

    @Override
    protected Layout<ILoggingEvent> createLayout(LoggerContext context, String defaultLogFormat) {
        Layout<ILoggingEvent> layout = super.createLayout(context, defaultLogFormat);

        if (ansi && layout instanceof PatternLayout patternLayout) {

            // converters are only created if "ansi" is on
            Set<ANSIConverter> converters = ansiConverters.get();

            // the layout is already started, so need to restart it for the new converters to take effect
            patternLayout.stop();
            MESSAGE_WORDS.forEach(w -> patternLayout.getInstanceConverterMap().put(w, () -> new ANSIMessageConverter(converters)));
            patternLayout.start();
        }

        return layout;
    }

    @Override
    public Appender<ILoggingEvent> createAppender(LoggerContext context, String defaultLogFormat) {
        ConsoleAppender<ILoggingEvent> appender = createConsoleAppender(context, defaultLogFormat);
        appender.start();
        return asAsync(appender);
    }

    protected ConsoleAppender<ILoggingEvent> createConsoleAppender(LoggerContext context, String defaultLogFormat) {
        ConsoleAppender<ILoggingEvent> appender = new ConsoleAppender<>();
        appender.setName(name);
        appender.setContext(context);
        appender.setTarget(target.getLogbackTarget());

        LayoutWrappingEncoder<ILoggingEvent> layoutEncoder = new LayoutWrappingEncoder<>();
        layoutEncoder.setLayout(createLayout(context, defaultLogFormat));
        appender.setEncoder(layoutEncoder);

        if (filters != null) {
            filters.forEach(filter -> appender.addFilter(filter.createFilter()));
        }

        appender.start();
        return appender;
    }
}
