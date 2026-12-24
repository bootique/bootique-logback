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

import ch.qos.logback.classic.LoggerContext;
import io.bootique.BQCoreModule;
import io.bootique.BQModule;
import io.bootique.junit.BQTest;
import io.bootique.junit.BQTestFactory;
import io.bootique.junit.BQTestTool;
import io.bootique.log.ANSIConverter;
import io.bootique.logback.unit.LogTester;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;

@BQTest
public class ANSIMessageConverterIT {

    private static final BQModule RED = b -> BQCoreModule.extend(b).addANSIConverter(RedConverter.class);

    @BQTestTool
    final BQTestFactory testFactory = new BQTestFactory().autoLoadModules();

    @BQTestTool
    final LogTester logTester = new LogTester(testFactory, "target/logs");

    private Map<String, String> files;

    private List<String> console(String config, Consumer<LoggerContext> logger, BQModule... modules) {
        PrintStream stdout = System.out;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        System.setOut(new PrintStream(out, true, StandardCharsets.UTF_8));
        try {
            files = logTester.run(
                    "classpath:io/bootique/logback/" + config,
                    l -> logger.accept(l.getLoggerContext()),
                    modules);
        } finally {
            System.setOut(stdout);
        }

        return out.toString(StandardCharsets.UTF_8).lines().toList();
    }

    @Test
    public void converterChecksLoggerName() {

        List<String> lines = console(
                "test-ansi.yml",
                c -> {
                    c.getLogger("red").info("one {}", 1);
                    c.getLogger("green").info("two");
                    c.getLogger("other").info("three");
                },
                RED,
                b -> BQCoreModule.extend(b).addANSIConverter(
                        (l, m) -> l.equals("green") ? "\u001b[32m" + m + "\u001b[0m" : m));

        assertEquals(List.of(
                "red: \u001b[31mone 1\u001b[0m",
                "green: \u001b[32mtwo\u001b[0m",
                "other: three"), lines);

        // other appenders are not affected
        assertEquals("red: one 1\ngreen: two\nother: three", files.get("plain.log"));
    }

    @Test
    public void offByDefault() {
        assertEquals(List.of("red: one"), console("test-ansi-off.yml", c -> c.getLogger("red").info("one"), RED));
    }

    @Test
    public void convertersNotCreatedIfOff() {
        BQModule module = b -> BQCoreModule.extend(b).addANSIConverter(FailsOnCreateConverter.class);
        assertEquals(List.of("red: one"), console("test-ansi-off.yml", c -> c.getLogger("red").info("one"), module));
    }

    @Test
    public void messageWordAliases() {

        // no colors in the truncated message
        assertEquals(
                List.of("\u001b[31mone\u001b[0m|\u001b[31mone\u001b[0m|ne"),
                console("test-ansi-words.yml", c -> c.getLogger("red").info("one"), RED));
    }

    @Test
    public void brokenConvertersAreSkipped() {

        List<String> lines = console(
                "test-ansi.yml",
                c -> c.getLogger("red").info("one"),
                b -> BQCoreModule.extend(b)
                        .addANSIConverter((l, m) -> {
                            throw new IllegalStateException("broken");
                        })
                        .addANSIConverter((l, m) -> null),
                RED);

        assertEquals(List.of("red: \u001b[31mone\u001b[0m"), lines);
    }

    @Test
    public void noConverters() {
        assertEquals(List.of("other: one"), console("test-ansi.yml", c -> c.getLogger("other").info("one")));
    }

    public static class FailsOnCreateConverter implements ANSIConverter {

        public FailsOnCreateConverter() {
            throw new IllegalStateException("Must not be created");
        }

        @Override
        public String convert(String loggerName, String message) {
            return message;
        }
    }

    public static class RedConverter implements ANSIConverter {

        @Override
        public String convert(String loggerName, String message) {
            return loggerName.equals("red") ? "\u001b[31m" + message + "\u001b[0m" : message;
        }
    }
}
