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

import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.ConsoleAppender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ConsoleAppenderFactoryTest {

    private LoggerContext mockContext;

    @BeforeEach
    public void before() {
        mockContext = new LoggerContext();
    }

    @Test
    public void createConsoleAppenderTarget_Default() {
        ConsoleAppenderFactory factory = new ConsoleAppenderFactory(Set::of);
        ConsoleAppender<ILoggingEvent> appender = factory.createConsoleAppender(mockContext, "%c{20}: %m%n");

        assertEquals(ch.qos.logback.core.joran.spi.ConsoleTarget.SystemOut.getName(), appender.getTarget());
    }

    @Test
    public void createConsoleAppenderTarget_Stderr() {
        ConsoleAppenderFactory factory = new ConsoleAppenderFactory(Set::of);
        factory.setTarget(ConsoleTarget.stderr);
        ConsoleAppender<ILoggingEvent> appender = factory.createConsoleAppender(mockContext, "%c{20}: %m%n");

        assertEquals(ch.qos.logback.core.joran.spi.ConsoleTarget.SystemErr.getName(), appender.getTarget());
    }

    @Test
    public void createConsoleAppenderTarget_Stdout() {
        ConsoleAppenderFactory factory = new ConsoleAppenderFactory(Set::of);
        factory.setTarget(ConsoleTarget.stdout);
        ConsoleAppender<ILoggingEvent> appender = factory.createConsoleAppender(mockContext, "%c{20}: %m%n");

        assertEquals(ch.qos.logback.core.joran.spi.ConsoleTarget.SystemOut.getName(), appender.getTarget());
    }

}
