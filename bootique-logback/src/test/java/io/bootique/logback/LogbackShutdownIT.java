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

package io.bootique.logback;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.Appender;
import io.bootique.BQRuntime;
import io.bootique.junit.BQTest;
import io.bootique.junit.BQTestFactory;
import io.bootique.junit.BQTestTool;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@BQTest
public class LogbackShutdownIT {

    @BQTestTool
    final BQTestFactory testFactory = new BQTestFactory();

    // Logback LoggerContext is a JVM singleton shared by all runtimes and owned by SLF4J. Runtime shutdown must stop
    // (and flush) the appenders the runtime created, and leave the context itself running
    @Test
    public void shutdown_StopsAppenders_RepeatedRuntimes() {
        for (int i = 0; i < 2; i++) {
            BQRuntime runtime = testFactory.app().module(LogbackModule.class).createRuntime();

            Logger root = runtime.getInstance(Logger.class);
            LoggerContext context = root.getLoggerContext();

            List<Appender<ILoggingEvent>> appenders = new ArrayList<>();
            for (Iterator<Appender<ILoggingEvent>> it = root.iteratorForAppenders(); it.hasNext(); ) {
                appenders.add(it.next());
            }
            assertFalse(appenders.isEmpty());

            runtime.shutdown();

            assertTrue(context.isStarted(), "Context stopped on shutdown in runtime " + i);
            assertFalse(root.iteratorForAppenders().hasNext(), "Appenders not detached on shutdown in runtime " + i);
            for (Appender<ILoggingEvent> a : appenders) {
                assertFalse(a.isStarted(), "Appender not stopped on shutdown in runtime " + i);
            }
        }
    }
}
